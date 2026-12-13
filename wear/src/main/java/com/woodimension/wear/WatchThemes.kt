package com.woodimension.wear

import android.content.Context
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.LocalReduceMotion
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Typography
import androidx.wear.compose.material3.dynamicColorScheme

/** The seed colours of a theme; everything else is worked out from them, dark, for a watch screen. */
data class ThemeSeeds(val primary: Color, val secondary: Color, val tertiary: Color)

object WatchPalettes {
    /** Light mode's background (also the window's, set before the app draws). */
    const val LIGHT_BACKGROUND: Int = 0xFFFBF7F2.toInt()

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

    /**
     * A dark Wear OS colour scheme from [seeds]; [highContrast] makes text and outlines stronger, and [highlight]
     * (0..4, 2 = the usual) is how strongly cards are tinted with the theme's colour.
     */
    fun scheme(seeds: ThemeSeeds, highContrast: Boolean, highlight: Int = 2): ColorScheme {
        val tint = (2 - highlight.coerceIn(0, 4)) * 0.022f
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
            surfaceContainerLow = lerp(surfaceTint, black, ((if (highContrast) 0.95f else 0.92f) + tint).coerceIn(0.8f, 0.98f)),
            surfaceContainer = lerp(surfaceTint, black, ((if (highContrast) 0.91f else 0.87f) + tint).coerceIn(0.74f, 0.96f)),
            surfaceContainerHigh = lerp(surfaceTint, black, ((if (highContrast) 0.86f else 0.81f) + tint).coerceIn(0.68f, 0.93f)),
            onSurface = if (highContrast) Color.White else text,
            onSurfaceVariant = if (highContrast) Color.White else lerp(text, surfaceTint, 0.25f).copy(alpha = 0.85f).compositeOverBlack(),
            outline = if (highContrast) Color(0xFFE8E2DA) else lerp(surfaceTint, black, 0.45f),
            outlineVariant = if (highContrast) Color(0xFFB8B0A6) else lerp(surfaceTint, black, 0.7f),
            background = black, onBackground = if (highContrast) Color.White else text,
        )
    }

    /**
     * The light version of [scheme]: a warm white background, softly tinted cards and dark text. The seeds are made
     * for black screens (pale), so the strong colours are deepened to read on white.
     */
    fun lightScheme(seeds: ThemeSeeds, highContrast: Boolean, highlight: Int = 2): ColorScheme {
        val tint = (2 - highlight.coerceIn(0, 4)) * 0.025f
        val white = Color.White
        val black = Color.Black
        fun strong(c: Color) = lerp(c, black, if (highContrast) 0.68f else 0.56f)
        fun container(c: Color) = lerp(c, white, if (highContrast) 0.45f else 0.35f)
        fun onContainer(c: Color) = lerp(c, black, 0.82f)
        val text = if (highContrast) black else Color(0xFF221C17)
        val surfaceTint = seeds.primary
        fun surface(amount: Float, min: Float, max: Float) = lerp(surfaceTint, white, (amount + tint).coerceIn(min, max))
        return ColorScheme(
            primary = strong(seeds.primary), primaryDim = lerp(strong(seeds.primary), white, 0.18f), primaryContainer = container(seeds.primary),
            onPrimary = white, onPrimaryContainer = onContainer(seeds.primary),
            secondary = strong(seeds.secondary), secondaryDim = lerp(strong(seeds.secondary), white, 0.18f), secondaryContainer = container(seeds.secondary),
            onSecondary = white, onSecondaryContainer = onContainer(seeds.secondary),
            tertiary = strong(seeds.tertiary), tertiaryDim = lerp(strong(seeds.tertiary), white, 0.18f), tertiaryContainer = container(seeds.tertiary),
            onTertiary = white, onTertiaryContainer = onContainer(seeds.tertiary),
            surfaceContainerLow = surface(if (highContrast) 0.86f else 0.78f, 0.6f, 0.95f),
            surfaceContainer = surface(if (highContrast) 0.78f else 0.68f, 0.5f, 0.9f),
            surfaceContainerHigh = surface(if (highContrast) 0.7f else 0.58f, 0.4f, 0.85f),
            onSurface = text,
            onSurfaceVariant = if (highContrast) black else lerp(text, strong(surfaceTint), 0.35f),
            outline = if (highContrast) Color(0xFF2E2620) else lerp(surfaceTint, black, 0.4f),
            outlineVariant = if (highContrast) Color(0xFF5A4E44) else lerp(surfaceTint, white, 0.2f),
            background = Color(LIGHT_BACKGROUND), onBackground = text,
            error = Color(0xFFB3261E), errorDim = Color(0xFFC6463E), errorContainer = Color(0xFFF9DEDC),
            onError = white, onErrorContainer = Color(0xFF410E0B),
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

/** The outline around buttons and cards (Button borders), or null. */
val LocalWatchBorder = staticCompositionLocalOf<androidx.compose.foundation.BorderStroke?> { null }

/** Quality, Balanced or Performance. */
val LocalWatchPerformance = staticCompositionLocalOf { WatchPerformance.Default }

/** How the ring's bubble moves, and how tabs change. */
val LocalRingStyle = staticCompositionLocalOf { RingStyle.Jelly }
val LocalWatchTransition = staticCompositionLocalOf { WatchTransition.Slide }

/** Button border thickness for each step, as on the phone. */
val BorderWidths = listOf(1f, 1.5f, 2f, 3f, 4f)

/** The bundled, trimmed Google Sans Flex (weight 300–900 and the rounded axis), at its usual weights. */
internal fun googleSansFlex(context: Context, rounded: Boolean): androidx.compose.ui.text.font.FontFamily =
    androidx.compose.ui.text.font.FontFamily(
        (300..900 step 100).map { w ->
            androidx.compose.ui.text.font.Font(
                "fonts/GoogleSansFlex.ttf", context.assets, weight = FontWeight(w),
                variationSettings = androidx.compose.ui.text.font.FontVariation.Settings(
                    androidx.compose.ui.text.font.FontVariation.weight(w),
                    androidx.compose.ui.text.font.FontVariation.Setting("ROND", if (rounded) 100f else 0f),
                ),
            )
        },
    )

private fun Typography.withFamily(family: androidx.compose.ui.text.font.FontFamily): Typography {
    fun TextStyle.f() = copy(fontFamily = family)
    return copy(
        displayLarge = displayLarge.f(), displayMedium = displayMedium.f(), displaySmall = displaySmall.f(),
        titleLarge = titleLarge.f(), titleMedium = titleMedium.f(), titleSmall = titleSmall.f(),
        labelLarge = labelLarge.f(), labelMedium = labelMedium.f(), labelSmall = labelSmall.f(),
        bodyLarge = bodyLarge.f(), bodyMedium = bodyMedium.f(), bodySmall = bodySmall.f(), bodyExtraSmall = bodyExtraSmall.f(),
        numeralExtraLarge = numeralExtraLarge.f(), numeralLarge = numeralLarge.f(), numeralMedium = numeralMedium.f(),
        numeralSmall = numeralSmall.f(), numeralExtraSmall = numeralExtraSmall.f(),
        arcLarge = arcLarge.copy(fontFamily = family), arcMedium = arcMedium.copy(fontFamily = family), arcSmall = arcSmall.copy(fontFamily = family),
    )
}

/** The whole app's look: theme colours, text size, bold text, high contrast, reduced motion and haptics. */
@Composable
fun WoodimensionWatchTheme(appearance: EffectiveAppearance, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val systemReduced = remember(context) { animationsOff(context) }
    val reduce = appearance.reduceMotion || systemReduced
    // Watch face colours: read again each time the app comes back, so a new watch face shows without a restart.
    var faceReads by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    if (appearance.theme == WatchTheme.WatchFace) {
        androidx.lifecycle.compose.LifecycleResumeEffect(Unit) { faceReads++; onPauseOrDispose { } }
    }
    val scheme = remember(appearance, faceReads) {
        val watchFace = if (appearance.theme == WatchTheme.WatchFace) dynamicColorScheme(context) else null
        val seeds = watchFace?.let { ThemeSeeds(it.primary, it.secondary, it.tertiary) }
            ?: WatchPalettes.seeds(appearance.theme, appearance.customMain, appearance.customAccent)
        when {
            // Light mode: the watch face's colours (or the theme's) as seeds for a light scheme.
            appearance.light -> WatchPalettes.lightScheme(seeds, appearance.highContrast, appearance.highlight)
            watchFace != null -> watchFace
            else -> WatchPalettes.scheme(seeds, appearance.highContrast, appearance.highlight)
        }
    }
    val base = MaterialTheme.typography
    val typography = remember(appearance.bold, appearance.font, base) {
        val family = when (appearance.font) {
            WatchFont.Rounded -> googleSansFlex(context, rounded = true)
            WatchFont.Flex -> googleSansFlex(context, rounded = false)
            WatchFont.Serif -> androidx.compose.ui.text.font.FontFamily.Serif
            WatchFont.System -> null
        }
        val withFont = if (family != null) base.withFamily(family) else base
        if (appearance.bold) withFont.bolder() else withFont
    }
    val border = if (appearance.borders) {
        androidx.compose.foundation.BorderStroke(
            BorderWidths[appearance.borderLevel.coerceIn(0, 4)].dp,
            if (appearance.highContrast) scheme.onSurface else scheme.outline,
        )
    } else null
    val density = LocalDensity.current
    // The built-in components (buttons, dialogs, pages) move the expressive way, or the calmer standard way with
    // Reduce motion or Performance.
    val motionScheme = if (reduce || appearance.performance == WatchPerformance.Performance) androidx.wear.compose.material3.MotionScheme.standard()
    else androidx.wear.compose.material3.MotionScheme.expressive()
    MaterialTheme(colorScheme = scheme, typography = typography, motionScheme = motionScheme) {
        CompositionLocalProvider(
            LocalDensity provides Density(density.density, density.fontScale * appearance.textSize),
            LocalReduceMotion provides reduce,
            LocalWatchReduceMotion provides reduce,
            LocalWatchHaptics provides appearance.haptics,
            LocalWatchMotion provides WatchMotion.of(appearance.animationStrength, appearance.ringStyle.name, appearance.performance),
            LocalWatchBorder provides border,
            LocalWatchPerformance provides appearance.performance,
            LocalRingStyle provides appearance.ringStyle,
            LocalWatchTransition provides appearance.transition,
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
