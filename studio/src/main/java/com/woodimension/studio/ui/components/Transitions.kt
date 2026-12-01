package com.woodimension.studio.ui.components

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.woodimension.studio.ui.theme.LocalReducedMotion

/** A gentle ease: starts softly and lands softly, so nothing about a screen change feels snappy. */
private val Gentle = CubicBezierEasing(0.3f, 0f, 0.2f, 1f)

private const val FadeInMillis = 420
private const val FadeOutMillis = 260
private const val SlideMillis = 520

/**
 * How Studio changes from one screen to another: the new screen fades in while sliding a short way in from the side
 * it's "ahead" on (right when going forward or deeper, left when going back), and the old one fades away the other way.
 * Soft and unhurried, in the way the customer app slides between tabs. With Reduce motion it's a short plain fade.
 */
@Composable
fun rememberStudioTransition(forward: Boolean): ContentTransform {
    val reduced = LocalReducedMotion.current
    return remember(forward, reduced) {
        if (reduced) {
            fadeIn(tween(160)) togetherWith fadeOut(tween(120))
        } else {
            val dir = if (forward) 1 else -1
            (fadeIn(tween(FadeInMillis, delayMillis = 90, easing = Gentle)) +
                slideInHorizontally(tween(SlideMillis, easing = Gentle)) { full -> dir * full / 5 }) togetherWith
                (fadeOut(tween(FadeOutMillis, easing = Gentle)) +
                    slideOutHorizontally(tween(SlideMillis, easing = Gentle)) { full -> -dir * full / 8 })
        }
    }
}
