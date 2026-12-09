package com.woodimension.wear

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.CompactButton
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text

/** One stop of the app tour: which tab it shows, and what to say about it. */
class WatchTourStep(val tab: RingDestination, val title: String, val text: String)

/**
 * The guided tour of the new Home and the tabs (the phone's "Take the app tour"). The ring's bubble moves to each tab
 * as the tour reaches it, with a card explaining what's there. Offered once on Home; any time from Settings › Help.
 */
object WatchAppTour {
    val steps = listOf(
        WatchTourStep(RingDestination.Home, "Seasonal ideas", "Home's banner changes with the seasons and the time of day. Tap it for gift ideas in the Shop."),
        WatchTourStep(RingDestination.Home, "My orders", "Your orders open from Home now: follow each one until it's ready, then show your pickup code."),
        WatchTourStep(RingDestination.Home, "Make Home yours", "Tap the pen at the top of Home to move, remove or add its parts."),
        WatchTourStep(RingDestination.Collection, "Collection", "Your registered pieces in a grid, a list or on a shelf, with a lamp if you like."),
        WatchTourStep(RingDestination.Discover, "Discover", "News from the workshop, how it works and the woods we use."),
        WatchTourStep(RingDestination.Shop, "Shop", "Every product, with a filter for type, price, wood and availability. You order on your phone."),
        WatchTourStep(RingDestination.Settings, "Settings", "Colours, motion and navigation. Take this tour again from Help."),
    )

    /** The step shown, or -1 when the tour isn't running. */
    var step by mutableIntStateOf(-1)
        private set

    val running: Boolean get() = step >= 0

    fun start() { step = 0 }
    fun next() { step = if (step + 1 < steps.size) step + 1 else -1 }
    fun back() { if (step > 0) step-- }
    fun close() { step = -1 }
}

/** Dims the page while the tour runs (drawn under the ring, so the ring stays bright and you see its bubble move). */
@Composable
fun WatchAppTourScrim() {
    val running = WatchAppTour.step >= 0
    val reduce = LocalWatchReduceMotion.current
    val dim by animateFloatAsState(if (running) 0.6f else 0f, if (reduce) tween(0) else tween(350), label = "tourDim")
    if (dim > 0f) {
        // Catches taps meant for the page underneath while the tour is open.
        Box(
            Modifier.fillMaxSize().graphicsLayer { alpha = dim / 0.6f }.background(Color.Black.copy(alpha = 0.6f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, enabled = running) {},
        )
    }
}

/**
 * The tour's card, drawn over the ring near the top of the screen so its buttons are never under the ring. [onTab]
 * switches to the tab the step is about.
 */
@Composable
fun WatchAppTourCard(current: RingDestination, onTab: (RingDestination) -> Unit) {
    val step = WatchAppTour.step
    val reduce = LocalWatchReduceMotion.current
    val haptics = LocalHapticFeedback.current
    val running = step >= 0
    LaunchedEffect(step) {
        val s = WatchAppTour.steps.getOrNull(step) ?: return@LaunchedEffect
        if (s.tab != current) onTab(s.tab)
    }
    AnimatedVisibility(
        visible = running,
        enter = if (reduce) fadeIn(tween(0)) else fadeIn() + scaleIn(initialScale = 0.85f, animationSpec = watchSpring(0.6f, 400f)),
        exit = if (reduce) fadeOut(tween(0)) else fadeOut() + scaleOut(targetScale = 0.9f),
        modifier = Modifier.fillMaxSize(),
    ) {
        Box(Modifier.fillMaxSize().padding(start = 20.dp, end = 20.dp, top = 24.dp), contentAlignment = Alignment.TopCenter) {
            val pop = watchSpring<Float>(0.6f, 500f)
            AnimatedContent(
                targetState = step.coerceAtLeast(0),
                transitionSpec = {
                    if (reduce) fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    else (fadeIn(tween(220, 90)) + scaleIn(initialScale = 0.92f, animationSpec = pop)) togetherWith fadeOut(tween(90))
                },
                label = "tourStep",
            ) { i ->
                val s = WatchAppTour.steps[i]
                Column(
                    Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(26.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp).semantics { paneTitle = "App tour" },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("${i + 1} of ${WatchAppTour.steps.size} · ${s.title}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center)
                    Text(s.text, style = MaterialTheme.typography.bodyExtraSmall, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        CompactButton(onClick = { WatchAppTour.close() }, colors = ButtonDefaults.outlinedButtonColors(), label = { Text("Skip") })
                        CompactButton(
                            onClick = { haptics.performHapticFeedback(HapticFeedbackType.SegmentTick); WatchAppTour.next() },
                            label = { Text(if (i == WatchAppTour.steps.size - 1) "Done" else "Next") },
                        )
                    }
                }
            }
        }
    }
}
