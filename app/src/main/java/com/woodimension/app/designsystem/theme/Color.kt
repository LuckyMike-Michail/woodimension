package com.woodimension.app.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/** Woodimension brand colours plus the tones used to render simulated wood. */
object WoodBrand {
    val BirchCream = Color(0xFFFAF0E2)
    val WarmBeige = Color(0xFFE8C49C)
    val SpruceCream = Color(0xFFF3E4BD)
    val Terracotta = Color(0xFFB96B42)
    val DarkWood = Color(0xFF50301F)
    val ForestGreen = Color(0xFF566B3D)

    val BirchWood = Color(0xFFEBD3AE)
    val BirchGrain = Color(0xFFC9A57A)
    val SpruceWood = Color(0xFFF0DCA8)
    val SpruceGrain = Color(0xFFCFAE6E)
    val Burn = Color(0xFF3A2114)
    val BurntEdge = Color(0xFF6B4128)
}

// Light scheme: the terracotta is deepened slightly so white labels on primary meet
// WCAG AA contrast; the original brand terracotta is used for accents and artwork.
internal val WoodLightColors: ColorScheme = lightColorScheme(
    primary = Color(0xFF9E5330),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDBCA),
    onPrimaryContainer = Color(0xFF3A1704),
    inversePrimary = Color(0xFFF2A67E),
    secondary = Color(0xFF566B3D),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD7EABB),
    onSecondaryContainer = Color(0xFF15200A),
    tertiary = Color(0xFF50301F),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE8C49C),
    onTertiaryContainer = Color(0xFF2C1709),
    background = Color(0xFFFAF0E2),
    onBackground = Color(0xFF2A1D15),
    surface = Color(0xFFFAF0E2),
    onSurface = Color(0xFF2A1D15),
    surfaceVariant = Color(0xFFF3E4BD),
    onSurfaceVariant = Color(0xFF574536),
    surfaceTint = Color(0xFF9E5330),
    inverseSurface = Color(0xFF3B2E25),
    inverseOnSurface = Color(0xFFFBEEE2),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    outline = Color(0xFF85705F),
    outlineVariant = Color(0xFFDCC8AE),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFFF8F0),
    surfaceDim = Color(0xFFE6D8C4),
    surfaceContainerLowest = Color(0xFFFFFCF7),
    surfaceContainerLow = Color(0xFFF8EDDC),
    surfaceContainer = Color(0xFFF4E6D0),
    surfaceContainerHigh = Color(0xFFEEDFC6),
    surfaceContainerHighest = Color(0xFFE8D7BB),
)

internal val WoodDarkColors: ColorScheme = darkColorScheme(
    primary = Color(0xFFF2A67E),
    onPrimary = Color(0xFF4A1E05),
    primaryContainer = Color(0xFF7D3D1C),
    onPrimaryContainer = Color(0xFFFFDBCA),
    inversePrimary = Color(0xFF9E5330),
    secondary = Color(0xFFBCD29E),
    onSecondary = Color(0xFF283618),
    secondaryContainer = Color(0xFF3E5228),
    onSecondaryContainer = Color(0xFFD7EABB),
    tertiary = Color(0xFFE8C49C),
    onTertiary = Color(0xFF3E2614),
    tertiaryContainer = Color(0xFF5E3D29),
    onTertiaryContainer = Color(0xFFF3E4BD),
    background = Color(0xFF1B130E),
    onBackground = Color(0xFFF1E4D6),
    surface = Color(0xFF1B130E),
    onSurface = Color(0xFFF1E4D6),
    surfaceVariant = Color(0xFF4D3E31),
    onSurfaceVariant = Color(0xFFD9C5AF),
    surfaceTint = Color(0xFFF2A67E),
    inverseSurface = Color(0xFFF1E4D6),
    inverseOnSurface = Color(0xFF3B2E25),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFFA28D7B),
    outlineVariant = Color(0xFF4D3E31),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF433730),
    surfaceDim = Color(0xFF1B130E),
    surfaceContainerLowest = Color(0xFF140D09),
    surfaceContainerLow = Color(0xFF231A14),
    surfaceContainer = Color(0xFF281E17),
    surfaceContainerHigh = Color(0xFF332821),
    surfaceContainerHighest = Color(0xFF3E322B),
)

/** Stronger text and outline contrast for the accessibility "High contrast" setting. */
internal fun ColorScheme.withHighContrast(): ColorScheme = copy(
    onSurfaceVariant = onSurface,
    outline = onSurface.copy(alpha = 0.85f),
    outlineVariant = onSurface.copy(alpha = 0.5f),
)
