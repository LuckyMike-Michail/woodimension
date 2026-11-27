package com.woodimension.app.designsystem.theme

import android.content.Context
import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import com.woodimension.app.data.model.ColorTheme

/** Main and accent seed colours for each ready-made colour theme. */
private val PresetSeeds: Map<ColorTheme, Pair<Color, Color>> = mapOf(
    ColorTheme.Forest to (Color(0xFF3D6B35) to Color(0xFF8A5A2B)),
    ColorTheme.Ocean to (Color(0xFF1F6A8A) to Color(0xFF3E8F7A)),
    ColorTheme.Lavender to (Color(0xFF7357A6) to Color(0xFFA65780)),
    ColorTheme.Rose to (Color(0xFFA8465F) to Color(0xFFB07A3A)),
    ColorTheme.Honey to (Color(0xFFA8741A) to Color(0xFF5E7D3A)),
    ColorTheme.Slate to (Color(0xFF4E6170) to Color(0xFF8A6A50)),
)

/** True when this theme can be shown on this phone (Wallpaper needs Android 12). */
fun ColorTheme.isAvailable(): Boolean = this != ColorTheme.Wallpaper || supportsDynamicColor

/**
 * The full light or dark colour scheme for a colour theme. Ready-made and custom themes are
 * generated from a main and an accent colour, the same way Material You builds a scheme from
 * the wallpaper, so text always has enough contrast whatever colours are picked.
 */
fun colorSchemeFor(
    theme: ColorTheme,
    dark: Boolean,
    customMain: Color,
    customAccent: Color,
    context: Context,
): ColorScheme = when (theme) {
    ColorTheme.Woodimension -> if (dark) WoodDarkColors else WoodLightColors
    ColorTheme.Wallpaper -> when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        else -> if (dark) WoodDarkColors else WoodLightColors
    }
    ColorTheme.Custom -> schemeFromSeeds(customMain, customAccent, dark)
    else -> {
        val (main, accent) = PresetSeeds.getValue(theme)
        schemeFromSeeds(main, accent, dark)
    }
}

/**
 * This colour's hue at lightness [tone] (CIE L*: 0 = black, 100 = white), with its
 * colourfulness scaled by [chroma]. Colourfulness is reduced step by step if the result
 * can't be shown on screen, so very light or dark tones fade gracefully to near-grey.
 */
private fun Color.atTone(tone: Float, chroma: Float = 1f): Color {
    val lab = convert(ColorSpaces.CieLab)
    var a = lab.green * chroma
    var b = lab.blue * chroma
    repeat(16) {
        val rgb = Color(tone, a, b, 1f, ColorSpaces.CieLab).convert(ColorSpaces.ExtendedSrgb)
        val inGamut = rgb.red in -0.002f..1.002f && rgb.green in -0.002f..1.002f && rgb.blue in -0.002f..1.002f
        if (inGamut) return rgb.convert(ColorSpaces.Srgb)
        a *= 0.85f
        b *= 0.85f
    }
    return Color(tone, 0f, 0f, 1f, ColorSpaces.CieLab).convert(ColorSpaces.Srgb)
}

/**
 * A Material colour scheme from two seeds, using Material's standard tones:
 * primary from the main colour, a quieter secondary from the same hue, tertiary from the
 * accent, and softly tinted neutrals for backgrounds and cards.
 */
internal fun schemeFromSeeds(main: Color, accent: Color, dark: Boolean): ColorScheme {
    fun p(t: Float) = main.atTone(t)
    fun s(t: Float) = main.atTone(t, chroma = 0.35f)
    fun a(t: Float) = accent.atTone(t)
    fun n(t: Float) = main.atTone(t, chroma = 0.06f)
    fun nv(t: Float) = main.atTone(t, chroma = 0.12f)
    return if (!dark) {
        lightColorScheme(
            primary = p(40f), onPrimary = p(100f), primaryContainer = p(90f), onPrimaryContainer = p(10f),
            inversePrimary = p(80f),
            secondary = s(40f), onSecondary = s(100f), secondaryContainer = s(90f), onSecondaryContainer = s(10f),
            tertiary = a(40f), onTertiary = a(100f), tertiaryContainer = a(90f), onTertiaryContainer = a(10f),
            background = n(98f), onBackground = n(10f),
            surface = n(98f), onSurface = n(10f),
            surfaceVariant = nv(90f), onSurfaceVariant = nv(30f),
            surfaceTint = p(40f),
            inverseSurface = n(20f), inverseOnSurface = n(95f),
            outline = nv(50f), outlineVariant = nv(80f),
            surfaceBright = n(98f), surfaceDim = n(87f),
            surfaceContainerLowest = n(100f), surfaceContainerLow = n(96f), surfaceContainer = n(94f),
            surfaceContainerHigh = n(92f), surfaceContainerHighest = n(90f),
        )
    } else {
        darkColorScheme(
            primary = p(80f), onPrimary = p(20f), primaryContainer = p(30f), onPrimaryContainer = p(90f),
            inversePrimary = p(40f),
            secondary = s(80f), onSecondary = s(20f), secondaryContainer = s(30f), onSecondaryContainer = s(90f),
            tertiary = a(80f), onTertiary = a(20f), tertiaryContainer = a(30f), onTertiaryContainer = a(90f),
            background = n(6f), onBackground = n(90f),
            surface = n(6f), onSurface = n(90f),
            surfaceVariant = nv(30f), onSurfaceVariant = nv(80f),
            surfaceTint = p(80f),
            inverseSurface = n(90f), inverseOnSurface = n(20f),
            outline = nv(60f), outlineVariant = nv(30f),
            surfaceBright = n(24f), surfaceDim = n(6f),
            surfaceContainerLowest = n(4f), surfaceContainerLow = n(10f), surfaceContainer = n(12f),
            surfaceContainerHigh = n(17f), surfaceContainerHighest = n(22f),
        )
    }
}
