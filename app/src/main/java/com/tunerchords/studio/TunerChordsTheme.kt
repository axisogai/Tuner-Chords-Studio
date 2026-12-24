package com.tunerchords.studio

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val StudioColorScheme = darkColorScheme(
    primary = Color(0xFFB7A2FF),
    onPrimary = Color(0xFF24134F),
    primaryContainer = Color(0xFF46366F),
    onPrimaryContainer = Color(0xFFE9DEFF),
    secondary = Color(0xFFB9B1D0),
    onSecondary = Color(0xFF292438),
    secondaryContainer = Color(0xFF383247),
    onSecondaryContainer = Color(0xFFE5DDF6),
    background = Color(0xFF101014),
    onBackground = Color(0xFFE8E6EF),
    surface = Color(0xFF17171D),
    onSurface = Color(0xFFE8E6EF),
    surfaceVariant = Color(0xFF25252E),
    onSurfaceVariant = Color(0xFFC4C0CE),
    outline = Color(0xFF55515F),
    outlineVariant = Color(0xFF393641),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005)
)

@Composable
fun TunerChordsTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = StudioColorScheme,
        content = content
    )
}
