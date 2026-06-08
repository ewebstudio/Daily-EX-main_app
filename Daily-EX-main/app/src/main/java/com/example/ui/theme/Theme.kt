package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimaryGreen,
    secondary = DarkSecondaryGreen,
    background = DarkBackground,
    surface = DarkSurface,
    onPrimary = OnDarkPrimary,
    onSecondary = Color.Black,
    onBackground = Color(0xFFE3E8E4),
    onSurface = Color(0xFFE3E8E4),
    error = Color(0xFFCF6679)
)

private val LightColorScheme = lightColorScheme(
    primary = ForestGreen,
    secondary = SoftEmerald,
    background = LightGreenBg,
    surface = LightSurface,
    onPrimary = OnLightPrimary,
    onSecondary = Color.White,
    onBackground = Color(0xFF1B211C),
    onSurface = Color(0xFF1B211C),
    error = AccentRed
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // We disable dynamicColor by default to guarantee our requested Green & White visual identity
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) {
        DarkColorScheme
    } else {
        LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
