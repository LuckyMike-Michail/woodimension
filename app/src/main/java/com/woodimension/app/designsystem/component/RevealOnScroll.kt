package com.woodimension.app.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onPlaced
import com.woodimension.app.designsystem.theme.LocalReducedMotion
import com.woodimension.app.designsystem.theme.RevealMotion
import com.woodimension.app.designsystem.theme.isPerformanceMode
import kotlinx.coroutines.launch

/**
 * Tracks which list items have already been shown on one screen.
 *
 * When a screen opens, only the items that fit on screen are built (the lists are lazy), and
 * they appear straight away. Items further down are built only when you scroll to them, and
 * fade and rise in quickly ([RevealMotion.DurationMillis]) the first time they appear, so weaker
 * phones never build the whole screen up front and nothing pops in abruptly.
 */
@Stable
class RevealOnScrollState internal constructor() {
    /** False during the screen's first frame: items built then are visible immediately. */
    internal var settled = false
    internal val seen = HashSet<Any>()
}

@Composable
fun rememberRevealOnScrollState(): RevealOnScrollState {
    val state = remember { RevealOnScrollState() }
    LaunchedEffect(state) {
        withFrameNanos { } // after the first frame, newly built items animate in
        state.settled = true
    }
    return state
}

/** Marks whether this item's fade has started. */
private class RevealStarted(var value: Boolean = false)

/** Fades and lifts this item in the first time it is scrolled into view (see [RevealOnScrollState]). */
@Composable
fun Modifier.revealOnScroll(state: RevealOnScrollState, key: Any): Modifier {
    // Reduce motion and Performance mode: items simply appear.
    val plain = LocalReducedMotion.current || isPerformanceMode
    val animate = remember(key) {
        val firstTime = state.seen.add(key)
        firstTime && state.settled && !plain
    }
    if (!animate) return this

    val progress = remember(key) { Animatable(0f) }
    val started = remember(key) { RevealStarted() }
    val scope = rememberCoroutineScope()
    return this
        // Start the moment the item is first placed on screen (not when the list builds it
        // slightly ahead of time). Launching straight from here, rather than via state and a
        // LaunchedEffect, saves a recomposition and a frame or two of blank space.
        .onPlaced {
            if (!started.value) {
                started.value = true
                scope.launch {
                    progress.animateTo(1f, tween(RevealMotion.DurationMillis, easing = RevealMotion.Easing))
                }
            }
        }
        .graphicsLayer {
            val p = progress.value
            alpha = p
            translationY = (1f - p) * RevealMotion.Rise.toPx()
        }
}

/** A lazy-list item that fades in on first scroll into view. */
fun LazyListScope.revealItem(
    state: RevealOnScrollState,
    key: Any,
    content: @Composable LazyItemScope.() -> Unit,
) {
    item(key = key) {
        val scope = this
        Box(Modifier.revealOnScroll(state, key)) { scope.content() }
    }
}
