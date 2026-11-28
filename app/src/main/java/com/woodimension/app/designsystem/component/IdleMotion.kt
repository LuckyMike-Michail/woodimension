package com.woodimension.app.designsystem.component

import android.os.SystemClock
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import com.woodimension.app.designsystem.theme.AmbientMotion
import com.woodimension.app.designsystem.theme.LocalAmbientMotion
import com.woodimension.app.designsystem.theme.isPerformanceMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

/** When the app was last touched, and whether decorative animations should be running. */
@Stable
class IdleTracker {
    var lastTouch: Long = SystemClock.uptimeMillis()
        private set
    var active by mutableStateOf(true)
        private set

    fun onTouch() {
        lastTouch = SystemClock.uptimeMillis()
        if (!active) active = true
    }

    internal fun goIdle() {
        active = false
    }
}

/** An [IdleTracker] that goes idle [AmbientMotion.IdleMillis] after the last touch. */
@Composable
fun rememberIdleTracker(): IdleTracker {
    val idle = remember { IdleTracker() }
    LaunchedEffect(idle) {
        while (true) {
            val quietFor = SystemClock.uptimeMillis() - idle.lastTouch
            if (quietFor >= AmbientMotion.IdleMillis) {
                idle.goIdle()
                snapshotFlow { idle.active }.first { it } // wait for the next touch
            } else {
                delay(AmbientMotion.IdleMillis - quietFor)
            }
        }
    }
    return idle
}

/** Notes every touch on this element and inside it, without taking it from what's underneath. */
fun Modifier.noteTouches(idle: IdleTracker): Modifier = pointerInput(idle) {
    awaitPointerEventScope {
        while (true) {
            awaitPointerEvent(PointerEventPass.Initial)
            idle.onTouch()
        }
    }
}

/**
 * Provides [LocalAmbientMotion] for screens shown outside the main app (the first-launch
 * welcome tour): decorative endless animations pause 10 s after the last touch, and stay
 * still in Performance mode.
 */
@Composable
fun AmbientMotionHost(content: @Composable () -> Unit) {
    val idle = rememberIdleTracker()
    CompositionLocalProvider(LocalAmbientMotion provides (idle.active && !isPerformanceMode)) {
        Box(Modifier.fillMaxSize().noteTouches(idle)) { content() }
    }
}
