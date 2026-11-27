package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val RiyaDarkColorScheme = darkColorScheme(
    primary = RiyaPrimary,
    onPrimary = Color.White,
    secondary = RiyaSecondary,
    onSecondary = Color.Black,
    tertiary = RiyaPinkAccent,
    background = RiyaDarkBackground,
    onBackground = RiyaTextPrimary,
    surface = RiyaSurface,
    onSurface = RiyaTextPrimary,
    surfaceVariant = RiyaSurfaceVariant,
    onSurfaceVariant = RiyaTextSecondary
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = RiyaDarkColorScheme,
        typography = Typography,
        content = content
    )
}
