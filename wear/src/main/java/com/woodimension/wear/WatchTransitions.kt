package com.woodimension.wear

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.TransformOrigin

/**
 * How a page looks part-way through a tab change, for each [WatchTransition] (the phone's page transitions, made for
 * a small round screen). [e] runs from -1 (about to come in) through 0 (showing) to 1 (gone); [direction] is 1 when
 * the new tab is to the right of the old one, -1 when it's to the left. [origin] is where Expand grows from.
 * [entering] says which page this is: it can't be told from the sign of [e], since a spring that overshoots 0 would
 * make the new page briefly look like the old one leaving (with Card swipe: a jolt sideways and a tilt at the end).
 */
fun GraphicsLayerScope.pageLook(
    style: WatchTransition, e: Float, direction: Int, origin: TransformOrigin = TransformOrigin.Center, entering: Boolean = e < 0f,
) {
    val w = size.width
    val h = size.height
    // Only Living is meant to bounce (its page drops in past its place and back); the others stop at their place.
    val bouncy = style == WatchTransition.Living
    val p = if (bouncy) -e else (-e).coerceIn(0f, 1f) // entering: 1 → 0
    val q = e.coerceIn(0f, 1f) // leaving: 0 → 1
    fun fade(x: Float) = x.coerceIn(0f, 1f)
    when (style) {
        WatchTransition.Slide -> if (entering) { translationX = direction * w / 3f * p; alpha = fade(1f - p * 1.2f) }
        else { translationX = -direction * w / 4f * q; alpha = fade(1f - q * 1.4f) }
        WatchTransition.Fade -> alpha = if (entering) fade(1f - p) else fade(1f - q)
        WatchTransition.Zoom -> if (entering) { scaleX = 1f - 0.12f * p; scaleY = scaleX; alpha = fade(1f - p) }
        else { scaleX = 1f + 0.06f * q; scaleY = scaleX; alpha = fade(1f - q * 1.3f) }
        // The old page is the top card, pulled off towards the new tab's side and tilting; the next lies beneath.
        WatchTransition.CardSwipe -> if (entering) { scaleX = 1f - 0.06f * p; scaleY = scaleX; alpha = fade(1f - 0.5f * p) }
        else {
            transformOrigin = TransformOrigin(0.5f, 1.4f)
            translationX = direction * w * 1.15f * q
            rotationZ = direction * 16f * q
        }
        // The new page slides over; the old one sinks back, smaller and dimmer.
        WatchTransition.DepthStack -> if (entering) translationX = direction * w * p
        else { scaleX = 1f - 0.1f * q; scaleY = scaleX; alpha = fade(1f - 0.6f * q) }
        // The new page grows out of the tab you tapped; the old one sinks back.
        WatchTransition.Expand -> if (entering) {
            transformOrigin = origin
            scaleX = (1f - 0.88f * p).coerceAtLeast(0.05f); scaleY = scaleX
            alpha = fade((1f - p) * 2f)
            clip = true
            shape = androidx.compose.foundation.shape.RoundedCornerShape(percent = (50 * p).toInt().coerceIn(0, 50))
        } else { scaleX = 1f - 0.08f * q; scaleY = scaleX; alpha = fade(1f - 0.7f * q) }
        // The new page drops in from above and bounces; the old one fades.
        WatchTransition.Living -> if (entering) { translationY = -h * 0.16f * p; alpha = fade(1f - p * 1.5f) }
        else alpha = fade(1f - q * 1.6f)
    }
}

/** True when the new page should be drawn under the old one (Card swipe: the old card is pulled off the top). */
fun WatchTransition.newPageBelow(): Boolean = this == WatchTransition.CardSwipe

/** The timing of a tab change in [style], tuned by the strength and performance settings in [motion]. */
fun pageSpec(style: WatchTransition, motion: WatchMotion, entering: Boolean): FiniteAnimationSpec<Float> = when (style) {
    WatchTransition.Fade -> tween(if (entering) 260 else 200)
    WatchTransition.Living -> if (entering) motion.spring(0.42f, 300f) else tween(200)
    // Settles without overshooting, whatever the strength: a bouncing card looks like it hit something.
    WatchTransition.CardSwipe -> if (entering) spring(1f, 300f * motion.speed) else spring(1f, 260f * motion.speed)
    WatchTransition.Expand -> motion.spring(0.82f, 300f)
    else -> motion.spring(0.85f, 320f)
}

/** Reduce motion and Performance: a short cross-fade, whatever is chosen. */
val QuickFade: FiniteAnimationSpec<Float> = tween(150)

@Suppress("unused") private val keep = listOf(snap<Float>(), spring<Float>())
