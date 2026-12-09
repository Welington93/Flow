package com.welington.flow

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.welington.flow.ai.AssistantFactory
import com.welington.flow.auth.GoogleAuthManager
import com.welington.flow.ui.CalendarScreen
import com.welington.flow.ui.CharacterScreen
import com.welington.flow.ui.FlowTheme
import com.welington.flow.ui.GoldScreen
import com.welington.flow.ui.MissionsScreen
import com.welington.flow.ui.MuseScreen
import com.welington.flow.ui.SettingsScreen
import kotlinx.coroutines.launch

/**
 * Single-activity host. Bottom navigation: Missões, Ficha, Calendário,
 * Ouro, Muse. No map yet — the map and the 3D scenario come later.
 */
class MainActivity : ComponentActivity() {

    private lateinit var googleAuth: GoogleAuthManager

    private val googleSignInLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        lifecycleScope.launch {
            googleAuth.handleSignInResult(result.data)
            googleAuth.syncCalendarToRepo((application as FlowApp).container.repo)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as FlowApp).container
        googleAuth = GoogleAuthManager(this, container.settings)
        val assistant = AssistantFactory.create(container.settings, container.repo)

        setContent {
            val darkMode by container.settings.darkMode.collectAsState(initialValue = false)
            FlowTheme(darkTheme = darkMode) {
                val navController = rememberNavController()
                val scope = rememberCoroutineScope()
                val googleSignedIn by googleAuth.isSignedIn.collectAsState()
                val googleEmail by googleAuth.email.collectAsState()

                Scaffold(
                    bottomBar = {
                        NavigationBar {
                            val backStack by navController.currentBackStackEntryAsState()
                            val current = backStack?.destination?.route
                            for (dest in Destinations) {
                                NavigationBarItem(
                                    selected = current == dest.route,
                                    onClick = {
                                        navController.navigate(dest.route) {
                                            popUpTo(navController.graph.startDestinationId) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = { Icon(dest.icon, contentDescription = dest.label) },
                                    label = { Text(dest.label) }
                                )
                            }
                        }
                    }
                ) { padding ->
                    NavHost(
                        navController = navController,
                        startDestination = "missoes",
                        modifier = Modifier.padding(padding)
                    ) {
                        composable("missoes") {
                            MissionsScreen(repo = container.repo)
                        }
                        composable("ficha") {
                            CharacterScreen(
                                repo = container.repo,
                                googleSignedIn = googleSignedIn,
                                googleEmail = googleEmail,
                                onGoogleSignInClick = {
                                    scope.launch {
                                        googleSignInLauncher.launch(googleAuth.buildSignInIntent())
                                    }
                                },
                                onOpenSettings = { navController.navigate("ajustes") }
                            )
                        }
                        composable("ajustes") {
                            SettingsScreen(
                                repo = container.repo,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable("calendario") {
                            CalendarScreen(repo = container.repo)
                        }
                        composable("ouro") {
                            GoldScreen(repo = container.repo)
                        }
                        composable("muse") {
                            MuseScreen(repo = container.repo, assistant = assistant)
                        }
                    }
                }
            }
        }
    }
}

private data class Destination(val route: String, val label: String, val icon: ImageVector)

private val Destinations = listOf(
    Destination("missoes", "Missões", Icons.Filled.List),
    Destination("ficha", "Ficha", Icons.Filled.Person),
    Destination("calendario", "Calendário", Icons.Filled.CalendarMonth),
    Destination("ouro", "Ouro", Icons.Filled.Savings),
    Destination("muse", "Muse", Icons.Filled.Chat)
)
