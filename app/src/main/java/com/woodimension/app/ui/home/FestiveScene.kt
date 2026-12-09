package com.woodimension.app.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import com.woodimension.app.designsystem.theme.LocalReducedMotion

/**
 * Christmas behind the banner's words, at [hour] of the day (the drawing itself is shared with the watch:
 * designkit's drawFestiveScene). With Reduce motion it's a still picture.
 */
@Composable
fun FestiveScene(hour: Float, modifier: Modifier = Modifier) {
    val reduced = LocalReducedMotion.current
    var time by remember { mutableFloatStateOf(2.6f) }
    if (!reduced) {
        LaunchedEffect(Unit) {
            val start = withFrameNanos { it }
            while (true) withFrameNanos { time = (it - start) / 1_000_000_000f }
        }
    }
    val flakes = remember { festiveFlakes() }
    val sky = remember(hour) { skyAt(hour) }
    // Time is read only while drawing: the scene redraws each frame without recomposing anything.
    Canvas(modifier) { drawFestiveScene(sky, time, flakes) }
}
