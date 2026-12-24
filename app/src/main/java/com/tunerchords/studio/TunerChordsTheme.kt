package com.tunerchords.studio

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * Paleta visual do Tuner & Chords Studio.
 *
 * O violeta escuro é usado em superfícies de destaque; a cor primária
 * permanece clara para manter contraste em botões, ícones e estados ativos.
 */
object StudioColors {
    val Background = Color(0xFF121316)
    val CardSurface = Color(0xFF1C1E22)
    val LavenderAccent = Color(0xFF4E4A66)
    val SubtleBorder = Color(0xFF34373D)
    val TextPrimary = Color(0xFFF1F2F5)
    val TextSecondary = Color(0xFF9EA3AE)
    val TunedGreen = Color(0xFF34D399)
    val WarningAmber = Color(0xFFF59E0B)

    // Contraste adequado para conteúdo interativo sobre superfícies escuras.
    val LavenderInteractive = Color(0xFFB7A2FF)
    val LavenderOnInteractive = Color(0xFF24134F)
    val LavenderContainerText = Color(0xFFE9DEFF)
}

private val StudioColorScheme = darkColorScheme(
    primary = StudioColors.LavenderInteractive,
    onPrimary = StudioColors.LavenderOnInteractive,
    primaryContainer = StudioColors.LavenderAccent,
    onPrimaryContainer = StudioColors.LavenderContainerText,
    secondary = Color(0xFFB9B1D0),
    onSecondary = Color(0xFF292438),
    secondaryContainer = Color(0xFF34313F),
    onSecondaryContainer = StudioColors.TextPrimary,
    tertiary = StudioColors.TunedGreen,
    onTertiary = Color(0xFF003826),
    background = StudioColors.Background,
    onBackground = StudioColors.TextPrimary,
    surface = StudioColors.CardSurface,
    onSurface = StudioColors.TextPrimary,
    surfaceVariant = Color(0xFF25282D),
    onSurfaceVariant = StudioColors.TextSecondary,
    outline = StudioColors.SubtleBorder,
    outlineVariant = Color(0xFF2B2E34),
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
