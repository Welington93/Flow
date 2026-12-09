package com.welington.flow.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.welington.flow.R

/**
 * Flow palette — the exact tokens of the web Flow's light theme
 * (`client/src/theme.css`): ivory parchment panels, double golden
 * frames, deep midnight-navy ink, pale Genshin gold trim (#d3bc8e)
 * and vibrant elemental colors over a bright sky-tinted ground.
 * The dark tokens come from the same file's `[data-theme="dark"]`.
 */
// Light theme
val Parchment = Color(0xFFECE5D8)
val Surface = Color(0xFFFBF8EF)
val SurfaceAlt = Color(0xFFE9DFC6)
val Ink = Color(0xFF333D55)
val Dim = Color(0xFF77694C)
val BorderGold = Color(0xFFC2A45C)
val Gold = Color(0xFF9C7C2E)
val GoldStrong = Color(0xFF7D611F)
val GoldBright = Color(0xFFE9C766)
val GoldLine = Color(0xFFD3BC8E)
val Live = Color(0xFF1C7FC2)
val Sea1 = Color(0xFF3E6FA8)
val Sea2 = Color(0xFF1C2C4E)
val Night = Color(0xFF16283D)

// Dark theme
val DarkBg = Color(0xFF0C1425)
val DarkSurface = Color(0xFF1B2745)
val DarkSurfaceAlt = Color(0xFF26355C)
val DarkText = Color(0xFFF3ECD9)
val DarkDim = Color(0xFFBCAE8D)
val DarkBorder = Color(0xFF9A7F42)
val DarkGoldLine = Color(0xFF8A6F35)

// Elemental / game bars
val HpGreen = Color(0xFF5DA23A)
val HpGreenBright = Color(0xFF96CC54)
val ManaBlue = Color(0xFF1F8AC2)
val ManaBlueBright = Color(0xFF56C2E8)
val HpRed = Color(0xFFC0392B)
val Leaf = Color(0xFF2E6B4F)

/** DM Sans — the Flow's main face (theme.css: weights 400–900). */
val DmSans = FontFamily(
    Font(R.font.dm_sans_regular, FontWeight.Normal),
    Font(R.font.dm_sans_medium, FontWeight.Medium),
    Font(R.font.dm_sans_semibold, FontWeight.SemiBold),
    Font(R.font.dm_sans_bold, FontWeight.Bold),
    Font(R.font.dm_sans_extrabold, FontWeight.ExtraBold),
    Font(R.font.dm_sans_black, FontWeight.Black)
)

/** Marcellus — the Flow's display face (`.font-display`, titles). */
val Marcellus = FontFamily(
    Font(R.font.marcellus_regular, FontWeight.Normal)
)

private val FlowTypography = Typography(
    displayLarge = TextStyle(fontFamily = Marcellus, fontWeight = FontWeight.Normal, fontSize = 48.sp, lineHeight = 52.sp, letterSpacing = 0.03.em),
    displayMedium = TextStyle(fontFamily = Marcellus, fontWeight = FontWeight.Normal, fontSize = 36.sp, lineHeight = 40.sp, letterSpacing = 0.03.em),
    displaySmall = TextStyle(fontFamily = Marcellus, fontWeight = FontWeight.Normal, fontSize = 30.sp, lineHeight = 36.sp, letterSpacing = 0.03.em),
    headlineLarge = TextStyle(fontFamily = Marcellus, fontWeight = FontWeight.Normal, fontSize = 30.sp, lineHeight = 36.sp, letterSpacing = 0.03.em),
    headlineMedium = TextStyle(fontFamily = Marcellus, fontWeight = FontWeight.Normal, fontSize = 24.sp, lineHeight = 32.sp, letterSpacing = 0.03.em),
    headlineSmall = TextStyle(fontFamily = Marcellus, fontWeight = FontWeight.Normal, fontSize = 20.sp, lineHeight = 28.sp, letterSpacing = 0.03.em),
    titleLarge = TextStyle(fontFamily = Marcellus, fontWeight = FontWeight.Normal, fontSize = 20.sp, lineHeight = 28.sp, letterSpacing = 0.03.em),
    titleMedium = TextStyle(fontFamily = DmSans, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 24.sp),
    titleSmall = TextStyle(fontFamily = DmSans, fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontFamily = DmSans, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = DmSans, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = DmSans, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontFamily = DmSans, fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontFamily = DmSans, fontWeight = FontWeight.Bold, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = DmSans, fontWeight = FontWeight.Bold, fontSize = 11.sp, lineHeight = 16.sp)
)

private val FlowLightColors = lightColorScheme(
    primary = Gold,
    onPrimary = Color.White,
    secondary = Leaf,
    onSecondary = Color.White,
    tertiary = Sea2,
    background = Parchment,
    onBackground = Ink,
    surface = Surface,
    onSurface = Ink,
    surfaceVariant = SurfaceAlt,
    onSurfaceVariant = Dim,
    outline = BorderGold,
    error = HpRed
)

private val FlowDarkColors = darkColorScheme(
    primary = GoldBright,
    onPrimary = Sea2,
    secondary = HpGreenBright,
    onSecondary = Sea2,
    tertiary = DarkText,
    background = DarkBg,
    onBackground = DarkText,
    surface = DarkSurface,
    onSurface = DarkText,
    surfaceVariant = DarkSurfaceAlt,
    onSurfaceVariant = DarkDim,
    outline = DarkBorder,
    error = Color(0xFFF0784F)
)

/** App theme. The Flow look is parchment by day, midnight navy by night. */
@Composable
fun FlowTheme(darkTheme: Boolean = false, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) FlowDarkColors else FlowLightColors,
        typography = FlowTypography,
        content = content
    )
}
