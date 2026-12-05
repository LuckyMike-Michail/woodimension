package com.woodimension.wear

import android.content.Context
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.wear.compose.foundation.LocalReduceMotion
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Typography
import androidx.wear.compose.material3.dynamicColorScheme

/** The seed colours of a theme; everything else is worked out from them, dark, for a watch screen. */
data class ThemeSeeds(val primary: Color, val secondary: Color, val tertiary: Color)

object WatchPalettes {
    fun seeds(theme: WatchTheme, customMain: Int = 0, customAccent: Int = 0): ThemeSeeds = when (theme) {
        WatchTheme.Woodimension, WatchTheme.WatchFace -> ThemeSeeds(Color(0xFFE0BE94), Color(0xFFA9CC9A), Color(0xFFF2B38C))
        WatchTheme.Forest -> ThemeSeeds(Color(0xFFA9CC9A), Color(0xFFCFE3A1), Color(0xFFE0BE94))
        WatchTheme.Ocean -> ThemeSeeds(Color(0xFF8FCDF0), Color(0xFF9FE0D4), Color(0xFFC3C6F5))
        WatchTheme.Lavender -> ThemeSeeds(Color(0xFFCDB8F5), Color(0xFFE6B8E8), Color(0xFFB8C8F5))
        WatchTheme.Rose -> ThemeSeeds(Color(0xFFF5B3C3), Color(0xFFF5C9A8), Color(0xFFE0B8F0))
        WatchTheme.Honey -> ThemeSeeds(Color(0xFFF5CE7A), Color(0xFFE8B98F), Color(0xFFC9D98F))
        WatchTheme.Slate -> ThemeSeeds(Color(0xFFBFC8D6), Color(0xFFA9C2CC), Color(0xFFD6C9BF))
        WatchTheme.Custom -> {
            // The phone's own colours, lifted so they read well on a black watch screen.
            val main = Color(customMain.takeIf { it != 0 } ?: 0xFFB5651D.toInt())
            val accent = Color(customAccent.takeIf { it != 0 } ?: 0xFF3D6B35.toInt())
            ThemeSeeds(lerp(main, Color.White, 0.45f), lerp(accent, Color.White, 0.45f), lerp(main, accent, 0.5f).let { lerp(it, Color.White, 0.5f) })
        }
    }

    /** A dark Wear OS colour scheme from [seeds]; [highContrast] makes text and outlines stronger. */
    fun scheme(seeds: ThemeSeeds, highContrast: Boolean): ColorScheme {
        val black = Color.Black
        fun container(c: Color) = lerp(c, black, if (highContrast) 0.78f else 0.70f)
        fun dim(c: Color) = lerp(c, black, 0.18f)
        val surfaceTint = seeds.primary
        val text = Color(0xFFF4EFE9)
        return ColorScheme(
            primary = seeds.primary, primaryDim = dim(seeds.primary), primaryContainer = container(seeds.primary),
            onPrimary = lerp(seeds.primary, black, 0.85f), onPrimaryContainer = lerp(seeds.primary, Color.White, 0.55f),
            secondary = seeds.secondary, secondaryDim = dim(seeds.secondary), secondaryContainer = container(seeds.secondary),
            onSecondary = lerp(seeds.secondary, black, 0.85f), onSecondaryContainer = lerp(seeds.secondary, Color.White, 0.55f),
            tertiary = seeds.tertiary, tertiaryDim = dim(seeds.tertiary), tertiaryContainer = container(seeds.tertiary),
            onTertiary = lerp(seeds.tertiary, black, 0.85f), onTertiaryContainer = lerp(seeds.tertiary, Color.White, 0.55f),
            surfaceContainerLow = lerp(surfaceTint, black, if (highContrast) 0.95f else 0.92f),
            surfaceContainer = lerp(surfaceTint, black, if (highContrast) 0.91f else 0.87f),
            surfaceContainerHigh = lerp(surfaceTint, black, if (highContrast) 0.86f else 0.81f),
            onSurface = if (highContrast) Color.White else text,
            onSurfaceVariant = if (highContrast) Color.White else lerp(text, surfaceTint, 0.25f).copy(alpha = 0.85f).compositeOverBlack(),
            outline = if (highContrast) Color(0xFFE8E2DA) else lerp(surfaceTint, black, 0.45f),
            outlineVariant = if (highContrast) Color(0xFFB8B0A6) else lerp(surfaceTint, black, 0.7f),
            background = black, onBackground = if (highContrast) Color.White else text,
        )
    }

    private fun Color.compositeOverBlack(): Color = Color(red * alpha, green * alpha, blue * alpha, 1f)
}

/** Haptics that do nothing, for when the person switched them off. */
private object NoHaptics : HapticFeedback {
    override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) = Unit
}

/** True when motion should be kept to a minimum: the setting, or Android's own "Remove animations". */
val LocalWatchReduceMotion = staticCompositionLocalOf { false }

/** Whether haptic clicks are on (the crown and bezel use it for their scroll ticks). */
val LocalWatchHaptics = staticCompositionLocalOf { true }

/** The whole app's look: theme colours, text size, bold text, high contrast, reduced motion and haptics. */
@Composable
fun WoodimensionWatchTheme(appearance: EffectiveAppearance, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val systemReduced = remember(context) { animationsOff(context) }
    val reduce = appearance.reduceMotion || systemReduced
    val scheme = remember(appearance) {
        val watchFace = if (appearance.theme == WatchTheme.WatchFace) dynamicColorScheme(context) else null
        watchFace ?: WatchPalettes.scheme(WatchPalettes.seeds(appearance.theme, appearance.customMain, appearance.customAccent), appearance.highContrast)
    }
    val base = MaterialTheme.typography
    val typography = remember(appearance.bold, base) { if (appearance.bold) base.bolder() else base }
    val density = LocalDensity.current
    MaterialTheme(colorScheme = scheme, typography = typography) {
        CompositionLocalProvider(
            LocalDensity provides Density(density.density, density.fontScale * appearance.textSize),
            LocalReduceMotion provides reduce,
            LocalWatchReduceMotion provides reduce,
            LocalWatchHaptics provides appearance.haptics,
            LocalWatchMotion provides if (appearance.fromPhone) WatchMotion.of(appearance.animationStrength, appearance.motionStyle) else WatchMotion.Default,
            *(if (appearance.haptics) emptyArray() else arrayOf(LocalHapticFeedback provides NoHaptics)),
        ) { content() }
    }
}

/** Android's own "Remove animations" (animator duration scale 0). */
fun animationsOff(context: Context): Boolean =
    Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f

private fun TextStyle.bolder(): TextStyle = copy(fontWeight = FontWeight(((fontWeight?.weight ?: 400) + 200).coerceAtMost(900)))

private fun Typography.bolder(): Typography = copy(
    displayLarge = displayLarge.bolder(), displayMedium = displayMedium.bolder(), displaySmall = displaySmall.bolder(),
    titleLarge = titleLarge.bolder(), titleMedium = titleMedium.bolder(), titleSmall = titleSmall.bolder(),
    labelLarge = labelLarge.bolder(), labelMedium = labelMedium.bolder(), labelSmall = labelSmall.bolder(),
    bodyLarge = bodyLarge.bolder(), bodyMedium = bodyMedium.bolder(), bodySmall = bodySmall.bolder(), bodyExtraSmall = bodyExtraSmall.bolder(),
    numeralExtraLarge = numeralExtraLarge.bolder(), numeralLarge = numeralLarge.bolder(), numeralMedium = numeralMedium.bolder(),
    numeralSmall = numeralSmall.bolder(), numeralExtraSmall = numeralExtraSmall.bolder(),
)

/** A wood's colour, for the little swatch beside a piece. */
fun woodColor(wood: String): Color = when (wood.lowercase()) {
    "birch" -> Color(0xFFE8D3A8)
    "spruce" -> Color(0xFFF1E2BF)
    "oak" -> Color(0xFFC49A6C)
    "walnut" -> Color(0xFF7A5232)
    else -> Color(0xFFD2B48C)
}

/** The theme's main colour as an ARGB int (for the tile, which isn't drawn with Compose). */
fun primaryArgb(appearance: EffectiveAppearance): Int = WatchPalettes.seeds(appearance.theme, appearance.customMain, appearance.customAccent).primary.toArgb()
