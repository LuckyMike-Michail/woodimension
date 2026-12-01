package com.woodimension.studio.ui.components

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.woodimension.studio.ui.theme.LocalReducedMotion

/**
 * How Studio changes from one screen to another: the customer app's "Fade" page transition. The new screen fades in
 * softly while the old one fades away quickly, with no movement. The springs are the app's own (fade in 700, fade out
 * 1800 stiffness), so it settles in a fraction of a second. With Reduce motion it's a short plain fade.
 *
 * [forward] is kept so call sites can say which way they're going; a fade looks the same either way.
 */
@Composable
@Suppress("UNUSED_PARAMETER")
fun rememberStudioTransition(forward: Boolean): ContentTransform {
    val reduced = LocalReducedMotion.current
    return remember(reduced) {
        if (reduced) fadeIn(tween(160)) togetherWith fadeOut(tween(120))
        else fadeIn(spring(dampingRatio = 1f, stiffness = 700f)) togetherWith fadeOut(spring(dampingRatio = 1f, stiffness = 1800f))
    }
}
