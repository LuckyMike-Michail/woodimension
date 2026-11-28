package com.woodimension.app.designsystem.theme

import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.woodimension.app.data.model.PerformanceMode

/** True when the user (in Appearance) or the system ("Remove animations") asked for reduced motion. */
val LocalReducedMotion = staticCompositionLocalOf { false }

/**
 * False once nobody has touched the app for [AmbientMotion.IdleMillis]. Decorative endless
 * animations (the turning logo, the turning and morphing shapes behind icons) pause then, so
 * the app can go fully idle and save battery, and carry on from where they stopped at the
 * next touch. Only those decorative loops read it; transitions and loading indicators don't.
 */
val LocalAmbientMotion = compositionLocalOf { true }

/**
 * Profile › Settings › Performance. In [PerformanceMode.Performance] the app trades its
 * heavier effects for speed: pages slide without cross-fading (fading two full screens
 * needs extra off-screen drawing every frame), title changes skip the blur and scale, bars
 * use quicker springs without overshoot, and decorative loops and scroll fade-ins are off.
 */
val LocalPerformanceMode = staticCompositionLocalOf { PerformanceMode.HighQuality }

/** True in Performance mode (see [LocalPerformanceMode]). */
val isPerformanceMode: Boolean
    @Composable @ReadOnlyComposable get() = LocalPerformanceMode.current == PerformanceMode.Performance

/** True in the balanced Default mode. */
val isDefaultPerformanceMode: Boolean
    @Composable @ReadOnlyComposable get() = LocalPerformanceMode.current == PerformanceMode.Default

object AmbientMotion {
    /** How long after the last touch decorative animations keep running. */
    const val IdleMillis = 10_000L
}

/**
 * Spring-based motion tokens in the spirit of the Material 3 Expressive motion scheme.
 * Every spec collapses to an instant snap when reduced motion is on.
 */
object WoodMotion {
    /** Bouncy spring for position, size and shape changes. */
    @Composable
    @ReadOnlyComposable
    fun <T> spatial(): FiniteAnimationSpec<T> =
        when {
            LocalReducedMotion.current -> snap()
            isPerformanceMode -> spring(dampingRatio = 0.85f, stiffness = 620f)
            isDefaultPerformanceMode -> spring(dampingRatio = 0.72f, stiffness = 500f)
            else -> spring(dampingRatio = 0.6f, stiffness = 380f)
        }

    /** Slower, softer spring for large or celebratory movements. */
    @Composable
    @ReadOnlyComposable
    fun <T> spatialSlow(): FiniteAnimationSpec<T> =
        when {
            LocalReducedMotion.current -> snap()
            isPerformanceMode -> spring(dampingRatio = 0.9f, stiffness = 320f)
            isDefaultPerformanceMode -> spring(dampingRatio = 0.7f, stiffness = 230f)
            else -> spring(dampingRatio = 0.55f, stiffness = 160f)
        }

    /** Non-bouncy spring for colour and opacity. */
    @Composable
    @ReadOnlyComposable
    fun <T> effects(): FiniteAnimationSpec<T> =
        when {
            LocalReducedMotion.current -> snap()
            isPerformanceMode -> spring(dampingRatio = 1f, stiffness = 2200f)
            isDefaultPerformanceMode -> spring(dampingRatio = 1f, stiffness = 1900f)
            else -> spring(dampingRatio = 1f, stiffness = 1600f)
        }
}

/**
 * Every tunable value for navigation motion, in one place: page transitions, the top title
 * crossfade and the floating navigation pill.
 *
 * How to tune a spring:
 * - dampingRatio: 1 = no bounce. Lower = more overshoot (0.8 ≈ 1.5%, 0.7 ≈ 4.6%, 0.6 ≈ 9.5%).
 * - stiffness: higher = faster. 400 settles in about 250–300 ms with damping 0.8.
 * Opacity uses critically damped springs (damping 1), so it never overshoots.
 */
object NavMotion {
    // ---- 1. Tab-to-tab page transition ---------------------------------------------------

    /** Slide of both pages. ~260 ms to settle, ~70% of the distance covered in the first 100 ms. */
    const val PageSlideDamping = 0.8f
    const val PageSlideStiffness = 400f

    /** Incoming page starts this fraction of the width off to the side. */
    const val PageEnterOffset = 0.75f

    /** Outgoing page drifts only this fraction of the width the other way. */
    const val PageExitOffset = 0.18f

    /** Incoming page fades 0 → 1 (about 90% visible after ~140 ms). */
    const val PageFadeInStiffness = 700f

    /** Outgoing page fades out quickly (mostly gone after ~100 ms), so the two overlap briefly. */
    const val PageFadeOutStiffness = 1800f

    // ---- Deeper screens (opening a product, settings page…), unchanged from before ------

    const val DeepSlideDamping = 0.78f
    const val DeepSlideStiffness = 400f
    const val DeepFadeInMillis = 240

    // ---- Reduced motion -------------------------------------------------------------------

    /** Plain crossfade used for pages and the title when reduced motion is on. */
    const val ReducedCrossfadeMillis = 150

    // ---- 2. Top title crossfade -----------------------------------------------------------

    /** Opacity of the old and new title (~180 ms). */
    const val TitleFadeStiffness = 600f

    /** Small vertical drift and scale of the titles as they cross. */
    const val TitleMoveDamping = 0.9f
    const val TitleMoveStiffness = 600f
    val TitleOffset = 5.dp
    const val TitleScale = 0.96f

    /** Blur radius at the start/end of the crossfade (Android 12 and newer only). */
    val TitleBlur = 4.dp

    /** How long Home shows the greeting before it crossfades to the app name. */
    const val GreetingHoldMillis = 2_500L

    // ---- 3. Floating navigation pill ------------------------------------------------------

    /** Capsule width (grow and shrink) and the whole bar's width. Bouncier than the page: ~7% overshoot (a few dp), ~310 ms. */
    const val PillDamping = 0.65f
    const val PillStiffness = 400f

    /** The old capsule squashes to this horizontal scale (a thin sliver) as it fades out. */
    const val PillSquashScale = 0.06f
    const val PillSquashStiffness = 900f

    /** Capsule opacity in and out. */
    const val PillFadeStiffness = 900f

    /** Icon and label colours between selected and unselected. */
    const val PillColorStiffness = 600f

    /** Press-down scale, how fast it goes down, and the bouncy release. */
    const val PressScale = 0.92f
    const val PressDownStiffness = 1500f
    const val PressReleaseDamping = 0.45f
    const val PressReleaseStiffness = 600f

    // ---- Sliding bubble: classic bar and landscape side pill --------------------------------

    /**
     * The bubble behind the selected icon slides to the new tab: its leading edge springs ahead
     * fast while the trailing edge follows more slowly, so it stretches, then lands with a
     * slight overshoot.
     */
    const val BubbleLeadingDamping = 0.62f
    const val BubbleLeadingStiffness = 700f
    const val BubbleTrailingDamping = 0.72f
    const val BubbleTrailingStiffness = 220f

    /** Show tab labels on/off: labels fade and collapse while the bar resizes (no bounce). */
    const val LabelToggleDamping = 1f
    const val LabelToggleStiffness = 400f

    // ---- Performance mode (Profile › Settings › Performance) -------------------------------

    /** Pages slide in from the full width (no fade, so no off-screen drawing), no overshoot, ~190 ms. */
    const val SnappyPageStiffness = 1200f
    const val SnappyPageEnterOffset = 1f
    const val SnappyPageExitOffset = 0.25f

    /** Title change: a quick plain crossfade (no blur, scale or drift). */
    const val SnappyTitleFadeStiffness = 1500f

    /** Navigation bar capsule and bubble: quick, without overshoot. */
    const val SnappyBarStiffness = 1000f

    // ---- Ready-made specs -----------------------------------------------------------------

    val pageSlide: SpringSpec<IntOffset> =
        spring(PageSlideDamping, PageSlideStiffness, IntOffset.VisibilityThreshold)
    val pageFadeIn: SpringSpec<Float> = spring(1f, PageFadeInStiffness)
    val pageFadeOut: SpringSpec<Float> = spring(1f, PageFadeOutStiffness)
    val deepSlide: SpringSpec<IntOffset> =
        spring(DeepSlideDamping, DeepSlideStiffness, IntOffset.VisibilityThreshold)
    val reducedFade: FiniteAnimationSpec<Float> = tween(ReducedCrossfadeMillis)

    val titleFade: SpringSpec<Float> = spring(1f, TitleFadeStiffness)
    val titleScale: SpringSpec<Float> = spring(TitleMoveDamping, TitleMoveStiffness)
    val titleOffset: SpringSpec<IntOffset> =
        spring(TitleMoveDamping, TitleMoveStiffness, IntOffset.VisibilityThreshold)

    val pill: SpringSpec<Float> = spring(PillDamping, PillStiffness)
    val pillSquash: SpringSpec<Float> = spring(1f, PillSquashStiffness)
    val pillFade: SpringSpec<Float> = spring(1f, PillFadeStiffness)
    val pillColor: SpringSpec<Color> = spring(1f, PillColorStiffness)
    val pressDown: SpringSpec<Float> = spring(1f, PressDownStiffness)
    val pressRelease: SpringSpec<Float> = spring(PressReleaseDamping, PressReleaseStiffness)
    val bubbleLeading: SpringSpec<Dp> = spring(BubbleLeadingDamping, BubbleLeadingStiffness, Dp.VisibilityThreshold)
    val bubbleTrailing: SpringSpec<Dp> = spring(BubbleTrailingDamping, BubbleTrailingStiffness, Dp.VisibilityThreshold)
    val labelToggle: SpringSpec<Float> = spring(LabelToggleDamping, LabelToggleStiffness, 0.001f)

    val snappyPageSlide: SpringSpec<IntOffset> = spring(1f, SnappyPageStiffness, IntOffset.VisibilityThreshold)
    val snappyTitleFade: SpringSpec<Float> = spring(1f, SnappyTitleFadeStiffness)
    val snappyBar: SpringSpec<Float> = spring(1f, SnappyBarStiffness)
    val snappyBubble: SpringSpec<Dp> = spring(1f, SnappyBarStiffness, Dp.VisibilityThreshold)
}

/**
 * Content on Home and in Creative Studio fading in as it scrolls into view. The timer starts
 * the moment an item is placed on screen: no start delay and no stagger.
 */
object RevealMotion {
    /** From invisible to fully visible. */
    const val DurationMillis = 500

    /** Quick ease-out: most of the fade happens in the first half. */
    val Easing: androidx.compose.animation.core.Easing = androidx.compose.animation.core.EaseOutCubic

    /** How far the item rises as it fades in. */
    val Rise = 16.dp
}

/**
 * True while the system's "Remove animations" accessibility setting (animator duration scale 0)
 * is on. Updates live if the user changes it while the app is open.
 */
@Composable
fun rememberSystemAnimationsOff(): Boolean {
    val resolver = LocalContext.current.contentResolver
    fun read() = Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    var off by remember(resolver) { mutableStateOf(read()) }
    DisposableEffect(resolver) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                off = read()
            }
        }
        resolver.registerContentObserver(
            Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE), false, observer,
        )
        onDispose { resolver.unregisterContentObserver(observer) }
    }
    return off
}
