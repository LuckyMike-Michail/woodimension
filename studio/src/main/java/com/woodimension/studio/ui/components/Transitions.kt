package com.woodimension.studio.ui.components

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.ui.unit.IntOffset
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.woodimension.studio.ui.theme.AnimationStrength
import com.woodimension.studio.ui.theme.LocalAnimationStrength
import com.woodimension.studio.ui.theme.LocalPageTransition
import com.woodimension.studio.ui.theme.LocalReducedMotion
import com.woodimension.studio.ui.theme.StudioPageTransition

/**
 * How Studio changes from one screen to another, following Settings › Appearance:
 *  - **Fade** (the default): the customer app's Fade. The new screen fades in softly while the old one fades away
 *    quickly, with no movement.
 *  - **Slide**: the customer app's tab slide. The new screen slides in from the side it is "ahead" on (right when
 *    going forward or deeper, left when going back) while the old one drifts a little the other way, both fading.
 * The slide springs follow the animation strength slider. With Reduce motion it's a short plain fade.
 */
@Composable
fun rememberStudioTransition(forward: Boolean): ContentTransform {
    val reduced = LocalReducedMotion.current
    val mode = LocalPageTransition.current
    val strength = LocalAnimationStrength.current
    return remember(reduced, mode, strength, forward) {
        val fadeIn = spring<Float>(dampingRatio = 1f, stiffness = 700f)
        val fadeOut = spring<Float>(dampingRatio = 1f, stiffness = 1800f)
        when {
            reduced -> fadeIn(tween(160)) togetherWith fadeOut(tween(120))
            mode == StudioPageTransition.Fade -> fadeIn(fadeIn) togetherWith fadeOut(fadeOut)
            else -> {
                val sign = if (forward) 1 else -1
                val slide = spring<IntOffset>(
                    dampingRatio = AnimationStrength.damped(strength, 0.8f),
                    stiffness = AnimationStrength.stiffer(strength, 400f),
                    visibilityThreshold = IntOffset.VisibilityThreshold,
                )
                (slideInHorizontally(slide) { w -> sign * (w * 0.75f).toInt() } + fadeIn(fadeIn)) togetherWith
                    (slideOutHorizontally(slide) { w -> -sign * (w * 0.18f).toInt() } + fadeOut(fadeOut))
            }
        }
    }
}
