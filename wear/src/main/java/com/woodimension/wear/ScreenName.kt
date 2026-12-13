package com.woodimension.wear

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.TimeText
import androidx.wear.compose.material3.timeTextCurvedText
import kotlinx.coroutines.delay

/** The screen being shown, and a count that goes up each time a screen is (re)entered. */
object ScreenNames {
    var title by mutableStateOf("")
        private set
    var shown by mutableIntStateOf(0)
        private set

    /** True while a screen hides the clock (the pickup code: white, and only the code matters there). */
    var hideClock by mutableStateOf(false)

    fun enter(title: String) {
        this.title = title
        shown++
    }
}

/** True inside Swipe between screens: no ring, and room at the bottom for the page dots. */
val LocalSwipeTabs = staticCompositionLocalOf { false }

/** False where a screen is only drawn behind another (Home under a swipe back), so it doesn't announce itself. */
val LocalAnnounceScreen = staticCompositionLocalOf { true }

/** Tells the top of the watch which screen this is, each time it comes to the front. */
@Composable
fun ScreenName(title: String) {
    if (!LocalAnnounceScreen.current) return
    LifecycleResumeEffect(title) {
        ScreenNames.enter(title)
        onPauseOrDispose { }
    }
}

/**
 * The top of the watch: the clock, or for about two seconds after a screen comes to the front, a bubble with the
 * screen's name in the clock's place. The bubble then shrinks and fades back into the clock.
 */
@Composable
fun ClockOrScreenName(enabled: Boolean) {
    val reduce = LocalWatchReduceMotion.current
    val motion = LocalWatchMotion.current
    var showing by remember { mutableStateOf(false) }
    val shown = ScreenNames.shown
    LaunchedEffect(shown, enabled) {
        if (!enabled || shown == 0) { showing = false; return@LaunchedEffect }
        showing = true
        delay(2000)
        showing = false
    }
    val p by animateFloatAsState(
        if (showing) 1f else 0f,
        if (reduce) tween(150) else if (showing) motion.spring(0.62f, 380f) else motion.spring(0.9f, 260f),
        label = "screenName",
    )
    val drop = with(LocalDensity.current) { 10.dp.toPx() }
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        if (!ScreenNames.hideClock) {
            // The theme's text colour, so the clock reads in Light mode too (the default is made for black screens).
            val clockStyle = androidx.wear.compose.material3.TimeTextDefaults.timeTextStyle(color = MaterialTheme.colorScheme.onBackground)
            TimeText(modifier = Modifier.graphicsLayer { alpha = (1f - p * 1.4f).coerceIn(0f, 1f) }) { time ->
                timeTextCurvedText(time, clockStyle)
            }
        }
        if (p > 0.01f) {
            val colors = MaterialTheme.colorScheme
            Box(
                Modifier
                    .padding(top = 8.dp)
                    .graphicsLayer {
                        alpha = p.coerceIn(0f, 1f)
                        // Grows out of the clock and melts back into it.
                        scaleX = 0.5f + 0.5f * p
                        scaleY = 0.7f + 0.3f * p
                        translationY = -drop * (1f - p)
                    }
                    .background(colors.primaryContainer, CircleShape)
                    .padding(horizontal = 14.dp, vertical = 4.dp),
            ) {
                Text(
                    ScreenNames.title, style = MaterialTheme.typography.labelMedium, color = colors.onPrimaryContainer,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
