package com.woodimension.studio.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.runtime.remember

/** True when Reduce motion is on (in Studio, or the system's "Remove animations"). */
val LocalReducedMotion = staticCompositionLocalOf { false }

// Woodimension's warm palette, the same tones as the customer app (app/.../designsystem/theme/Color.kt).
// TODO: move the shared palette into :shared once the customer app's theme is split out.
private val Light: ColorScheme = lightColorScheme(
    primary = Color(0xFF9E5330), onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDBCA), onPrimaryContainer = Color(0xFF3A1704),
    secondary = Color(0xFF566B3D), onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD7EABB), onSecondaryContainer = Color(0xFF15200A),
    tertiary = Color(0xFF50301F), onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE8C49C), onTertiaryContainer = Color(0xFF2C1709),
    background = Color(0xFFFAF0E2), onBackground = Color(0xFF2A1D15),
    surface = Color(0xFFFAF0E2), onSurface = Color(0xFF2A1D15),
    surfaceVariant = Color(0xFFF3E4BD), onSurfaceVariant = Color(0xFF574536),
    error = Color(0xFFBA1A1A), onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6), onErrorContainer = Color(0xFF410002),
    outline = Color(0xFF85705F), outlineVariant = Color(0xFFDCC8AE),
    surfaceContainerLowest = Color(0xFFFFFCF7), surfaceContainerLow = Color(0xFFF8EDDC),
    surfaceContainer = Color(0xFFF4E6D0), surfaceContainerHigh = Color(0xFFEEDFC6), surfaceContainerHighest = Color(0xFFE8D7BB),
)

private val Dark: ColorScheme = darkColorScheme(
    primary = Color(0xFFF2A67E), onPrimary = Color(0xFF4A1E05),
    primaryContainer = Color(0xFF7D3D1C), onPrimaryContainer = Color(0xFFFFDBCA),
    secondary = Color(0xFFBCD29E), onSecondary = Color(0xFF283618),
    secondaryContainer = Color(0xFF3E5228), onSecondaryContainer = Color(0xFFD7EABB),
    tertiary = Color(0xFFE8C49C), onTertiary = Color(0xFF3E2614),
    tertiaryContainer = Color(0xFF5E3D29), onTertiaryContainer = Color(0xFFF3E4BD),
    background = Color(0xFF1B130E), onBackground = Color(0xFFF1E4D6),
    surface = Color(0xFF1B130E), onSurface = Color(0xFFF1E4D6),
    surfaceVariant = Color(0xFF4D3E31), onSurfaceVariant = Color(0xFFD9C5AF),
    error = Color(0xFFFFB4AB), onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A), onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFFA28D7B), outlineVariant = Color(0xFF4D3E31),
    surfaceContainerLowest = Color(0xFF140D09), surfaceContainerLow = Color(0xFF231A14),
    surfaceContainer = Color(0xFF281E17), surfaceContainerHigh = Color(0xFF332821), surfaceContainerHighest = Color(0xFF3E322B),
)

/** True black backgrounds (pixels off on OLED screens), with the cards still tinted so they stand apart. */
private fun ColorScheme.toPureBlack(): ColorScheme {
    fun dim(color: Color, amount: Float) = lerp(color, Color.Black, amount)
    return copy(
        background = Color.Black, surface = Color.Black, surfaceDim = Color.Black, surfaceContainerLowest = Color.Black,
        surfaceContainerLow = dim(surfaceContainerLow, 0.65f), surfaceContainer = dim(surfaceContainer, 0.55f),
        surfaceContainerHigh = dim(surfaceContainerHigh, 0.45f), surfaceContainerHighest = dim(surfaceContainerHighest, 0.35f),
        surfaceVariant = dim(surfaceVariant, 0.35f),
    )
}

enum class ThemeChoice(val label: String) { System("System"), Light("Light"), Dark("Dark") }

@Composable
fun StudioTheme(
    themeChoice: ThemeChoice = ThemeChoice.System,
    dynamicColour: Boolean = false,
    reducedMotion: Boolean = false,
    pureBlack: Boolean = false,
    textSize: TextSize = TextSize.Default,
    font: StudioFont = StudioFont.Rounded,
    boldText: Boolean = false,
    pageTransition: StudioPageTransition = StudioPageTransition.Fade,
    animationStrength: Int = DEFAULT_ANIMATION_STRENGTH,
    content: @Composable () -> Unit,
) {
    val dark = when (themeChoice) {
        ThemeChoice.System -> isSystemInDarkTheme()
        ThemeChoice.Light -> false
        ThemeChoice.Dark -> true
    }
    val context = LocalContext.current
    val scheme = when {
        dynamicColour && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        dark -> Dark
        else -> Light
    }
    val finalScheme = if (dark && pureBlack) scheme.toPureBlack() else scheme
    val density = LocalDensity.current
    val scaledDensity = remember(density, textSize) { Density(density.density, density.fontScale * textSize.factor) }
    val typography = studioTypography(rememberStudioFontFamily(font), boldText)
    CompositionLocalProvider(
        LocalReducedMotion provides reducedMotion, LocalDensity provides scaledDensity,
        LocalPageTransition provides pageTransition, LocalAnimationStrength provides animationStrength,
    ) {
        MaterialTheme(
            colorScheme = finalScheme,
            shapes = StudioShapes,
            typography = typography,
            motionScheme = if (reducedMotion) MotionScheme.standard() else MotionScheme.expressive(),
            content = content,
        )
    }
}
