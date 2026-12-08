package com.woodimension.app.designsystem.theme

import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.unit.Dp
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import com.woodimension.app.data.model.ColorTheme
import com.woodimension.app.data.model.DEFAULT_CUSTOM_ACCENT
import com.woodimension.app.data.model.DEFAULT_CUSTOM_MAIN
import com.woodimension.app.data.model.PerformanceMode
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp

/** Generous, rounded corners throughout. */
val WoodimensionShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(30.dp),
    extraLarge = RoundedCornerShape(40.dp),
)

/**
 * OLED variant of a dark scheme: backgrounds become true black (pixels switched off), and
 * cards, sheets and bars become much darker versions of their usual colours, so they still
 * stand apart from the background and keep their warm tint. Text and accents are unchanged.
 */
private fun ColorScheme.toPureBlack(): ColorScheme {
    fun dim(color: Color, amount: Float) = lerp(color, Color.Black, amount)
    return copy(
        background = Color.Black,
        surface = Color.Black,
        surfaceDim = Color.Black,
        surfaceContainerLowest = Color.Black,
        surfaceContainerLow = dim(surfaceContainerLow, 0.65f),
        surfaceContainer = dim(surfaceContainer, 0.55f),
        surfaceContainerHigh = dim(surfaceContainerHigh, 0.45f),
        surfaceContainerHighest = dim(surfaceContainerHighest, 0.35f),
        surfaceBright = dim(surfaceBright, 0.3f),
        surfaceVariant = dim(surfaceVariant, 0.35f),
    )
}

/**
 * With Material You and/or pure black on, cards, rows and the navigation pill (the container
 * colours) take on a soft tint of the accent colour while resting. On pure black they would
 * otherwise be near-black grey, and with Material You they'd barely show the wallpaper colours.
 * Text colours are unchanged; the tint is light enough to keep contrast.
 */
private fun ColorScheme.withAccentContainers(dark: Boolean, level: Int): ColorScheme {
    // Appearance › Highlight strength: five steps, subtle to strong (step 2 is the default).
    val steps = if (dark) DarkHighlightSteps else LightHighlightSteps
    val base = steps[level.coerceIn(0, steps.lastIndex)]
    fun tint(color: Color, extra: Float) = lerp(color, primary, base + extra)
    return copy(
        surfaceContainerLow = tint(surfaceContainerLow, 0f),
        surfaceContainer = tint(surfaceContainer, 0.02f),
        surfaceContainerHigh = tint(surfaceContainerHigh, 0.03f),
        surfaceContainerHighest = tint(surfaceContainerHighest, 0.04f),
    )
}

// How much of the accent colour is mixed into containers at each highlight step.
private val DarkHighlightSteps = listOf(0.06f, 0.10f, 0.14f, 0.20f, 0.28f)
private val LightHighlightSteps = listOf(0.03f, 0.05f, 0.08f, 0.12f, 0.16f)

/** Border thicknesses offered by Appearance › Button borders, thinnest first. */
val ButtonBorderWidths = listOf(1.dp, 1.5.dp, 2.dp, 3.dp, 4.dp)

/**
 * Border around large clickable cards, rows and the navigation pill, or null when button
 * borders are off. Read it with `border = LocalButtonBorder.current` on those surfaces.
 */
val LocalButtonBorder = staticCompositionLocalOf<BorderStroke?> { null }

/** Whether the active colour scheme is dark (screens use it for artwork). */
val LocalDarkTheme = staticCompositionLocalOf { false }

val supportsDynamicColor: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

@Composable
fun WoodimensionTheme(
    darkTheme: Boolean,
    /** Woodimension's own colours, the wallpaper's (Material You), a ready-made theme, or Custom. */
    colorTheme: ColorTheme = ColorTheme.Woodimension,
    /** Main and accent colours for the Custom theme. */
    customMain: Color = Color(DEFAULT_CUSTOM_MAIN),
    customAccent: Color = Color(DEFAULT_CUSTOM_ACCENT),
    highContrast: Boolean = false,
    reducedMotion: Boolean = false,
    textScale: Float = 1f,
    pureBlack: Boolean = false,
    /** Border thickness for large clickable surfaces; null for no border. */
    buttonBorderWidth: Dp? = null,
    /** Accent tint strength step (0 to 4) used with Material You / pure black. */
    highlightLevel: Int = 2,
    /** High quality or Performance (Profile › Settings › Performance). */
    performanceMode: PerformanceMode = PerformanceMode.HighQuality,
    /** How the floating navigation pill moves. */
    pillAnimation: com.woodimension.app.data.model.PillAnimation = com.woodimension.app.data.model.PillAnimation.Jelly,
    /** How strong the app's springs are (0 = Softer to 11 = Rougher). */
    animationStrength: Int = com.woodimension.app.data.model.DEFAULT_ANIMATION_STRENGTH,
    /** How screens change: slide, fade or zoom. */
    pageTransition: com.woodimension.app.data.model.PageTransition = com.woodimension.app.data.model.PageTransition.Slide,
    /** The typeface used across the app. */
    appFont: com.woodimension.app.data.model.AppFont = com.woodimension.app.data.model.AppFont.Rounded,
    /** Steps every text weight up two levels. */
    boldText: Boolean = false,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val theme = if (colorTheme.isAvailable()) colorTheme else ColorTheme.Woodimension
    // Generated schemes are only rebuilt when an input changes.
    val base = remember(theme, darkTheme, customMain, customAccent, context) {
        colorSchemeFor(theme, darkTheme, customMain, customAccent, context)
    }
    val contrasted = if (highContrast) base.withHighContrast() else base
    val blackened = if (darkTheme && pureBlack) contrasted.toPureBlack() else contrasted
    // Highlight strength applies to every theme except Woodimension's own (unless pure black is on).
    val accented = theme != ColorTheme.Woodimension || (darkTheme && pureBlack)
    val colorScheme = if (accented) blackened.withAccentContainers(darkTheme, highlightLevel) else blackened
    val typography = rememberWoodTypography(appFont, boldText)

    // Accent-coloured borders alongside the accent tint; a neutral outline otherwise.
    val borderColor = if (accented) colorScheme.primary.copy(alpha = 0.7f) else colorScheme.outline
    val buttonBorder = remember(buttonBorderWidth, borderColor) {
        buttonBorderWidth?.let { BorderStroke(it, borderColor) }
    }

    // In-app text size setting, applied on top of the system font scale.
    val density = LocalDensity.current
    val scaledDensity = remember(density, textScale) {
        Density(density = density.density, fontScale = density.fontScale * textScale)
    }

    CompositionLocalProvider(
        LocalReducedMotion provides reducedMotion,
        LocalPerformanceMode provides performanceMode,
        LocalPillAnimation provides pillAnimation,
        LocalAnimationStrength provides animationStrength,
        LocalPageTransition provides pageTransition,
        LocalDarkTheme provides darkTheme,
        LocalDensity provides scaledDensity,
        LocalButtonBorder provides buttonBorder,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            // The softest strengths use Material's standard motion (settles without overshoot) wherever it applies.
            motionScheme = if (reducedMotion || AnimationStrength.usesStandardMotion(animationStrength)) MotionScheme.standard() else MotionScheme.expressive(),
            shapes = WoodimensionShapes,
            typography = typography,
        ) {
            PreloadAppFonts(appFont)
            // Anything not inside a surface (a see-through bar, for one) takes the theme's text colour instead of
            // plain black, which can't be seen in dark mode.
            androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides colorScheme.onBackground) {
                content()
            }
        }
    }
}
