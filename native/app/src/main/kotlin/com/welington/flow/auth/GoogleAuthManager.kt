package com.welington.flow.auth

import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Scope
import com.welington.flow.data.FlowRepository
import com.welington.flow.data.SettingsStore
import com.welington.flow.ui.FLOW_ZONE
import com.welington.flow.ui.todayKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

/**
 * Google Sign-In + read-only Google Calendar sync ("Minha Agenda").
 *
 * The OAuth client ID comes from [SettingsStore]: the Flow Web client ID
 * ships as the default (see [SettingsStore.DEFAULT_GOOGLE_CLIENT_ID]) and
 * can still be changed on the device. It is a public identifier, not a
 * secret — no real credential is ever committed to the repo.
 *
 * Calendar sync is best-effort: any failure (not signed in, no token,
 * no network, non-200 HTTP) just returns without throwing.
 */
class GoogleAuthManager(context: Context, private val settings: SettingsStore) {

    data class GoogleAccount(val email: String, val displayName: String?)

    companion object {
        const val CALENDAR_READONLY_SCOPE =
            "https://www.googleapis.com/auth/calendar.readonly"
        private const val CALENDAR_EVENTS_URL =
            "https://www.googleapis.com/calendar/v3/calendars/primary/events"
    }

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _isSignedIn = MutableStateFlow(false)
    val isSignedIn: StateFlow<Boolean> = _isSignedIn.asStateFlow()

    private val _email = MutableStateFlow<String?>(null)
    val email: StateFlow<String?> = _email.asStateFlow()

    /** Latest Google OAuth client ID from settings (Flow Web client by default). */
    @Volatile
    private var clientId: String = SettingsStore.DEFAULT_GOOGLE_CLIENT_ID

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    init {
        scope.launch {
            settings.googleClientId.collect { clientId = it }
        }
        // Restore an existing session, if any.
        GoogleSignIn.getLastSignedInAccount(appContext)?.let { account ->
            _isSignedIn.value = true
            _email.value = account.email
        }
    }

    private fun buildClient(): GoogleSignInClient {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestScopes(Scope(CALENDAR_READONLY_SCOPE))
            .requestServerAuthCode(clientId)
            .build()
        return GoogleSignIn.getClient(appContext, gso)
    }

    /** Intent to launch with an ActivityResultLauncher (StartActivityForResult). */
    fun buildSignInIntent(): Intent = buildClient().signInIntent

    /**
     * Resolves the sign-in result. Returns the signed-in account, or null
     * when the user cancelled or sign-in failed.
     */
    suspend fun handleSignInResult(data: Intent?): GoogleAccount? {
        if (data == null) return null
        return try {
            val account =
                GoogleSignIn.getSignedInAccountFromIntent(data).getResult(ApiException::class.java)
            val googleAccount = GoogleAccount(
                email = account.email ?: "",
                displayName = account.displayName
            )
            _isSignedIn.value = true
            _email.value = googleAccount.email.ifBlank { null }
            googleAccount
        } catch (_: Exception) {
            null
        }
    }

    /** Signs out of Google and clears the local session state. */
    fun signOut() {
        buildClient().signOut()
        _isSignedIn.value = false
        _email.value = null
    }

    /**
     * Syncs today's events from the primary Google Calendar into the repo.
     * Best-effort: any failure just returns without throwing.
     */
    suspend fun syncCalendarToRepo(repo: FlowRepository) {
        try {
            withContext(Dispatchers.IO) {
                if (!_isSignedIn.value) return@withContext
                val account = GoogleSignIn.getLastSignedInAccount(appContext)
                    ?: return@withContext
                val androidAccount = account.account ?: return@withContext

                val token = try {
                    GoogleAuthUtil.getToken(
                        appContext,
                        androidAccount,
                        "oauth2:$CALENDAR_READONLY_SCOPE"
                    )
                } catch (_: Exception) {
                    return@withContext
                } ?: return@withContext

                val today = LocalDate.now(FLOW_ZONE)
                val timeMin = today.atStartOfDay(FLOW_ZONE).toInstant()
                val timeMax = today.plusDays(1).atStartOfDay(FLOW_ZONE).toInstant()
                val url = CALENDAR_EVENTS_URL.toHttpUrl().newBuilder()
                    .addQueryParameter("timeMin", DateTimeFormatter.ISO_INSTANT.format(timeMin))
                    .addQueryParameter("timeMax", DateTimeFormatter.ISO_INSTANT.format(timeMax))
                    .addQueryParameter("singleEvents", "true")
                    .addQueryParameter("orderBy", "startTime")
                    .build()

                val request = Request.Builder()
                    .url(url)
                    .header("Authorization", "Bearer $token")
                    .get()
                    .build()

                val events = httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@withContext
                    val body = response.body?.string() ?: return@withContext
                    parseEvents(body, todayKey())
                }
                repo.events.replaceDayFromCalendar(todayKey(), events)
            }
        } catch (_: Exception) {
            // Best-effort sync: never crash the app.
        }
    }

    private fun parseEvents(body: String, dateKey: String): List<com.welington.flow.data.DayEvent> {
        val items = JSONObject(body).optJSONArray("items") ?: return emptyList()
        val result = mutableListOf<com.welington.flow.data.DayEvent>()
        for (i in 0 until items.length()) {
            val item = items.optJSONObject(i) ?: continue
            val googleId = item.optString("id")
            if (googleId.isBlank()) continue
            val title = item.optString("summary").ifBlank { "Sem título" }
            val startMillis = parseEventTime(item.optJSONObject("start")) ?: continue
            val endMillis = parseEventTime(item.optJSONObject("end"))
                ?: (startMillis + TimeUnit.HOURS.toMillis(1))
            result += com.welington.flow.data.DayEvent(
                id = googleId,
                title = title,
                startMillis = startMillis,
                endMillis = endMillis,
                dateKey = dateKey,
                status = "vivo",
                place = "Acampamento"
            )
        }
        return result
    }

    /**
     * Parses a Calendar `start`/`end` object: `dateTime` (RFC 3339) for
     * timed events, or `date` (all-day) at midnight in the Flow timezone.
     */
    private fun parseEventTime(obj: JSONObject?): Long? {
        if (obj == null) return null
        val dateTime = obj.optString("dateTime")
        if (dateTime.isNotBlank()) {
            return try {
                Instant.parse(dateTime).toEpochMilli()
            } catch (_: Exception) {
                null
            }
        }
        val date = obj.optString("date")
        if (date.isNotBlank()) {
            return try {
                LocalDate.parse(date).atStartOfDay(FLOW_ZONE).toInstant().toEpochMilli()
            } catch (_: Exception) {
                null
            }
        }
        return null
    }
}
