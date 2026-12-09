package com.welington.flow.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Flow palette — same tokens as the web Flow and the Figma design. */
val Parchment = Color(0xFFE9DEC6)
val Surface = Color(0xFFFAF3DF)
val Gold = Color(0xFFA86E0C)
val GoldLight = Color(0xFFE9B949)
val Night = Color(0xFF16283D)
val Ink = Color(0xFF1F2A44)
val Leaf = Color(0xFF2E6B4F)
val HpRed = Color(0xFFB3402E)
val ManaBlue = Color(0xFF3E6FB0)

private val FlowColors = lightColorScheme(
    primary = Gold,
    onPrimary = Color.White,
    secondary = Leaf,
    onSecondary = Color.White,
    tertiary = Night,
    background = Parchment,
    onBackground = Ink,
    surface = Surface,
    onSurface = Ink,
    surfaceVariant = Color(0xFFEFE6CB),
    onSurfaceVariant = Ink,
    error = HpRed
)

/** App theme. Dark theme is a later step; the Flow look is parchment. */
@Composable
fun FlowTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FlowColors,
        content = content
    )
}
