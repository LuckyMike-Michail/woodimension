package com.woodimension.studio.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf

/** Steps on the animation strength slider: positions 0 (Softer) to [MAX_ANIMATION_STRENGTH] (Rougher). */
const val MAX_ANIMATION_STRENGTH: Int = 11

/** The middle step leaves every spring as designed. */
const val DEFAULT_ANIMATION_STRENGTH: Int = 5

/** How screens change (Settings › Appearance › Page transitions), the same two choices as the customer app. */
enum class StudioPageTransition(val label: String, val description: String) {
    Slide("Slide", "The new screen slides in while the old one drifts away."),
    Fade("Fade", "One screen fades into the next, with no movement."),
}

val LocalPageTransition = staticCompositionLocalOf { StudioPageTransition.Fade }
val LocalAnimationStrength = staticCompositionLocalOf { DEFAULT_ANIMATION_STRENGTH }

/**
 * The animation strength slider, as in the customer app: going Softer raises the damping (to no overshoot at the
 * softest step) and slows springs a little; going Rougher lowers the damping (more overshoot and wobble) and speeds
 * them up. The middle step is the springs as designed.
 */
object AnimationStrength {
    fun damped(step: Int, damping: Float): Float {
        val s = step.coerceIn(0, MAX_ANIMATION_STRENGTH)
        return if (s <= DEFAULT_ANIMATION_STRENGTH) {
            val softer = (DEFAULT_ANIMATION_STRENGTH - s) / DEFAULT_ANIMATION_STRENGTH.toFloat()
            damping + (1f - damping) * softer
        } else {
            val rougher = (s - DEFAULT_ANIMATION_STRENGTH) / (MAX_ANIMATION_STRENGTH - DEFAULT_ANIMATION_STRENGTH).toFloat()
            (damping - 0.2f * rougher).coerceAtLeast(0.3f)
        }
    }

    fun stiffer(step: Int, stiffness: Float): Float {
        val s = step.coerceIn(0, MAX_ANIMATION_STRENGTH)
        return if (s <= DEFAULT_ANIMATION_STRENGTH) {
            stiffness * (1f - 0.12f * (DEFAULT_ANIMATION_STRENGTH - s) / DEFAULT_ANIMATION_STRENGTH.toFloat())
        } else {
            stiffness * (1f + 0.15f * (s - DEFAULT_ANIMATION_STRENGTH) / (MAX_ANIMATION_STRENGTH - DEFAULT_ANIMATION_STRENGTH).toFloat())
        }
    }
}
