package com.woodimension.studio.ui.theme

import android.content.Context
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp

/*
 * Studio's colour themes, the same as the customer app's Appearance › Colour theme
 * (app/.../designsystem/theme/ColorThemes.kt): Woodimension's own, the wallpaper's (Material You), six ready-made
 * themes and Custom, built from a main and an accent colour the way Material You builds a scheme.
 */

enum class StudioColorTheme(val label: String) {
    Woodimension("Woodimension"),
    Wallpaper("Wallpaper"),
    Forest("Forest"),
    Ocean("Ocean"),
    Lavender("Lavender"),
    Rose("Rose"),
    Honey("Honey"),
    Slate("Slate"),
    Custom("Custom");

    val available: Boolean get() = this != Wallpaper || Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    fun description(): String = when (this) {
        Woodimension -> "Woodimension: warm wood tones"
        Wallpaper -> if (available) "Wallpaper: Material You colours" else "Wallpaper needs Android 12 or newer"
        Custom -> "Custom: your own main and accent colours"
        else -> "$label: ready-made theme"
    }
}

/** Default Custom colours: terracotta main, forest green accent (as in the customer app). */
const val DEFAULT_CUSTOM_MAIN: Int = 0xFFB5651D.toInt()
const val DEFAULT_CUSTOM_ACCENT: Int = 0xFF3D6B35.toInt()

private val PresetSeeds: Map<StudioColorTheme, Pair<Color, Color>> = mapOf(
    StudioColorTheme.Forest to (Color(0xFF3D6B35) to Color(0xFF8A5A2B)),
    StudioColorTheme.Ocean to (Color(0xFF1F6A8A) to Color(0xFF3E8F7A)),
    StudioColorTheme.Lavender to (Color(0xFF7357A6) to Color(0xFFA65780)),
    StudioColorTheme.Rose to (Color(0xFFA8465F) to Color(0xFFB07A3A)),
    StudioColorTheme.Honey to (Color(0xFFA8741A) to Color(0xFF5E7D3A)),
    StudioColorTheme.Slate to (Color(0xFF4E6170) to Color(0xFF8A6A50)),
)

/** The light or dark scheme for [theme]; [woodLight] / [woodDark] are Studio's own Woodimension colours. */
fun studioSchemeFor(theme: StudioColorTheme, dark: Boolean, customMain: Color, customAccent: Color, context: Context, woodLight: ColorScheme, woodDark: ColorScheme): ColorScheme =
    when (theme) {
        StudioColorTheme.Woodimension -> if (dark) woodDark else woodLight
        StudioColorTheme.Wallpaper ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) (if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context))
            else if (dark) woodDark else woodLight
        StudioColorTheme.Custom -> schemeFromSeeds(customMain, customAccent, dark)
        else -> PresetSeeds.getValue(theme).let { (main, accent) -> schemeFromSeeds(main, accent, dark) }
    }

/** This colour's hue at lightness [tone] (CIE L*), its colourfulness scaled by [chroma] and kept on screen. */
private fun Color.atTone(tone: Float, chroma: Float = 1f): Color {
    val lab = convert(ColorSpaces.CieLab)
    var a = lab.green * chroma
    var b = lab.blue * chroma
    repeat(16) {
        val rgb = Color(tone, a, b, 1f, ColorSpaces.CieLab).convert(ColorSpaces.ExtendedSrgb)
        if (rgb.red in -0.002f..1.002f && rgb.green in -0.002f..1.002f && rgb.blue in -0.002f..1.002f) return rgb.convert(ColorSpaces.Srgb)
        a *= 0.85f
        b *= 0.85f
    }
    return Color(tone, 0f, 0f, 1f, ColorSpaces.CieLab).convert(ColorSpaces.Srgb)
}

/** A Material scheme from two seeds, with Material's standard tones (the customer app's schemeFromSeeds). */
internal fun schemeFromSeeds(main: Color, accent: Color, dark: Boolean): ColorScheme {
    fun p(t: Float) = main.atTone(t)
    fun s(t: Float) = main.atTone(t, chroma = 0.35f)
    fun a(t: Float) = accent.atTone(t)
    fun n(t: Float) = main.atTone(t, chroma = 0.06f)
    fun nv(t: Float) = main.atTone(t, chroma = 0.12f)
    return if (!dark) {
        lightColorScheme(
            primary = p(40f), onPrimary = p(100f), primaryContainer = p(90f), onPrimaryContainer = p(10f), inversePrimary = p(80f),
            secondary = s(40f), onSecondary = s(100f), secondaryContainer = s(90f), onSecondaryContainer = s(10f),
            tertiary = a(40f), onTertiary = a(100f), tertiaryContainer = a(90f), onTertiaryContainer = a(10f),
            background = n(98f), onBackground = n(10f), surface = n(98f), onSurface = n(10f),
            surfaceVariant = nv(90f), onSurfaceVariant = nv(30f), surfaceTint = p(40f),
            inverseSurface = n(20f), inverseOnSurface = n(95f), outline = nv(50f), outlineVariant = nv(80f),
            surfaceBright = n(98f), surfaceDim = n(87f),
            surfaceContainerLowest = n(100f), surfaceContainerLow = n(96f), surfaceContainer = n(94f),
            surfaceContainerHigh = n(92f), surfaceContainerHighest = n(90f),
        )
    } else {
        darkColorScheme(
            primary = p(80f), onPrimary = p(20f), primaryContainer = p(30f), onPrimaryContainer = p(90f), inversePrimary = p(40f),
            secondary = s(80f), onSecondary = s(20f), secondaryContainer = s(30f), onSecondaryContainer = s(90f),
            tertiary = a(80f), onTertiary = a(20f), tertiaryContainer = a(30f), onTertiaryContainer = a(90f),
            background = n(6f), onBackground = n(90f), surface = n(6f), onSurface = n(90f),
            surfaceVariant = nv(30f), onSurfaceVariant = nv(80f), surfaceTint = p(80f),
            inverseSurface = n(90f), inverseOnSurface = n(20f), outline = nv(60f), outlineVariant = nv(30f),
            surfaceBright = n(24f), surfaceDim = n(6f),
            surfaceContainerLowest = n(4f), surfaceContainerLow = n(10f), surfaceContainer = n(12f),
            surfaceContainerHigh = n(17f), surfaceContainerHighest = n(22f),
        )
    }
}

/** Stronger text and outlines (Appearance › High contrast). */
internal fun ColorScheme.withHighContrast(): ColorScheme = copy(
    onSurfaceVariant = onSurface,
    outline = onSurface.copy(alpha = 0.85f),
    outlineVariant = onSurface.copy(alpha = 0.5f),
)

/** Highlight strength: how much of the accent colour tints cards, rows and the pill (five steps). */
const val MAX_HIGHLIGHT_LEVEL = 4
private val DarkHighlightSteps = listOf(0.06f, 0.10f, 0.14f, 0.20f, 0.28f)
private val LightHighlightSteps = listOf(0.03f, 0.05f, 0.08f, 0.12f, 0.16f)

internal fun ColorScheme.withAccentContainers(dark: Boolean, level: Int): ColorScheme {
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

/** Button border thicknesses (Appearance › Button borders), thinnest first. */
val ButtonBorderWidths = listOf(1.dp, 1.5.dp, 2.dp, 3.dp, 4.dp)

/** The border around large clickable cards, rows and the pill, or null when borders are off. */
val LocalButtonBorder = staticCompositionLocalOf<BorderStroke?> { null }

/** How the pill shows the chosen tab's name (Appearance › Navigation bar). */
enum class PillLabels(val label: String, val description: String) {
    Brief("For a moment", "The name shows when you arrive, then melts away"),
    Always("Always", "The chosen tab always shows its name"),
    Never("Never", "Icons only"),
}

val LocalPillLabels = staticCompositionLocalOf { PillLabels.Brief }
