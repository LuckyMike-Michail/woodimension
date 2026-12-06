package com.woodimension.wear

import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * How springy the watch's animations are, following the phone (Match my phone): its animation strength and its
 * navigation bar style. Gentler than the phone: a small round screen close to the eye needs less movement.
 */
data class WatchMotion(
    /** Added to every spring's damping (more = less bounce), kept between 0.3 and 1. */
    val dampingShift: Float = 0f,
    /** Multiplies every spring's stiffness (more = quicker). */
    val speed: Float = 1f,
) {
    fun <T> spring(damping: Float, stiffness: Float): SpringSpec<T> =
        androidx.compose.animation.core.spring(dampingRatio = (damping + dampingShift).coerceIn(0.3f, 1f), stiffness = stiffness * speed)

    companion object {
        val Default = WatchMotion()

        /** [strength] 0..11 (5 = the usual feel); [style] the ring style's name; [performance] calms things down. */
        fun of(strength: Int, style: String, performance: WatchPerformance = WatchPerformance.Default): WatchMotion {
            // Half the phone's own strength effect: softer below 5 (more damping, a little slower), livelier above.
            val s = strength.coerceIn(0, 11)
            val fromStrength = if (s <= 5) (5 - s) / 5f * 0.25f else -(s - 5) / 6f * 0.12f
            val speedFromStrength = if (s <= 5) 1f - (5 - s) / 5f * 0.1f else 1f + (s - 5) / 6f * 0.1f
            val (styleDamping, styleSpeed) = when (style) {
                "Calm" -> 0.25f to 0.9f
                "Liquid" -> 0.1f to 0.85f
                "Magnet" -> 0.05f to 1.15f
                "Bouncy", "Hop" -> -0.03f to 1f
                else -> 0f to 1f // Jelly: the watch's own feel
            }
            // Performance: quicker and settled (less work per change, easier on the battery).
            val (perfDamping, perfSpeed) = if (performance == WatchPerformance.Performance) 0.3f to 1.35f else 0f to 1f
            return WatchMotion((fromStrength + styleDamping + perfDamping).coerceIn(-0.15f, 0.6f), speedFromStrength * styleSpeed * perfSpeed)
        }
    }
}

val LocalWatchMotion = staticCompositionLocalOf { WatchMotion.Default }

/** A spring tuned by the phone's motion settings. */
@Composable
@ReadOnlyComposable
fun <T> watchSpring(damping: Float, stiffness: Float = androidx.compose.animation.core.Spring.StiffnessMedium): SpringSpec<T> =
    LocalWatchMotion.current.spring(damping, stiffness)

@Suppress("unused") private val keepSpring = spring<Float>()
