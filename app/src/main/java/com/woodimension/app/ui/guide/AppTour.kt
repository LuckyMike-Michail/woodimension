package com.woodimension.app.ui.guide

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateRectAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.woodimension.app.designsystem.rememberWoodHaptics
import com.woodimension.app.designsystem.theme.LocalReducedMotion
import kotlinx.coroutines.delay

/** One stop on the tour: the part of the screen it points at, and what it says. */
class TourStep(val target: String, val title: String, val text: String)

/**
 * The guided tour of Home: offered once to someone who has just finished the welcome tour (or started from
 * Profile), it dims the screen and moves a spotlight over the parts that matter most, one at a time, each with a
 * short explanation. Parts that aren't on screen (a widget removed from Home, the classic navigation bar) are
 * skipped.
 */
object AppTour {
    val steps = listOf(
        TourStep(Targets.BANNER, "Seasonal ideas", "This banner changes with the seasons and the time of day. Its button takes you to gift ideas for the time of year."),
        TourStep(Targets.DESIGNS, "Your designs", "Everything you design in Creative Studio shows up here. Tap + to start a keychain, bookmark or coaster."),
        TourStep(Targets.ORDERS, "My orders", "Follow your orders here, from your request to ready to collect. The number shows how many are in progress."),
        TourStep(Targets.CUSTOMISE, "Make Home yours", "Tap the pen to move, remove or add the parts of Home."),
        TourStep(Targets.PROFILE, "Profile", "Your name, badges, settings, appearance and help."),
        TourStep(Targets.tab("Collection"), "Collection", "Register the pieces you own with the code on their certificate, then see them in a grid, a list or on your shelf."),
        TourStep(Targets.tab("Studio"), "Creative Studio", "Design your piece, see it engraved live and in your room, then send it to Woodimension to be made."),
        TourStep(Targets.tab("Discover"), "Discover", "The woods we use, how to care for your pieces, and what's coming next in Woodimension Labs."),
        TourStep(Targets.tab("Shop"), "Shop", "Every product, including the ones on their way, with a filter for price, wood and type."),
    )

    object Targets {
        const val BANNER = "banner"
        const val DESIGNS = "designs"
        const val ORDERS = "orders"
        const val CUSTOMISE = "customise"
        const val PROFILE = "profile"
        fun tab(name: String) = "tab-$name"
    }

    sealed interface Phase {
        data object Hidden : Phase
        /** "Want a quick look around?" */
        data object Offer : Phase
        data class Touring(val step: Int) : Phase
    }

    var phase by mutableStateOf<Phase>(Phase.Hidden)
        private set

    /** Where each part of the screen is, in window coordinates (kept up to date by [tourTarget]). */
    internal val targets = mutableStateMapOf<String, Rect>()

    fun offer() { if (phase == Phase.Hidden) phase = Phase.Offer }

    /** Asked for from elsewhere (Profile): starts once Home is showing and its parts are in place. */
    internal var startRequested by mutableStateOf(false)
    fun requestStart() { startRequested = true }
    fun start() { phase = Phase.Touring(nextShown(-1, 1) ?: return close()) }
    fun close() { phase = Phase.Hidden }

    fun next() {
        val now = (phase as? Phase.Touring)?.step ?: return
        phase = nextShown(now, 1)?.let { Phase.Touring(it) } ?: Phase.Hidden
    }

    fun back() {
        val now = (phase as? Phase.Touring)?.step ?: return
        nextShown(now, -1)?.let { phase = Phase.Touring(it) }
    }

    /** The next step (in [direction]) whose part is on screen. */
    private fun nextShown(from: Int, direction: Int): Int? {
        var i = from + direction
        while (i in steps.indices) {
            if (targets[steps[i].target]?.takeIf { it.width > 0f && it.height > 0f } != null) return i
            i += direction
        }
        return null
    }

    internal fun isFirstShown(step: Int) = nextShown(step, -1) == null
    internal fun isLastShown(step: Int) = nextShown(step, 1) == null
    internal fun shownCount() = steps.count { targets[it.target] != null }
    internal fun shownIndex(step: Int) = steps.take(step + 1).count { targets[it.target] != null }
}

/** A navigation tab the tour can point at (the pill, the classic bar and the side rail all use it). */
fun tourTargetModifier(tabLabel: String): Modifier = Modifier.tourTarget(AppTour.Targets.tab(tabLabel))

/** Marks a part of the screen the tour can point at. */
fun Modifier.tourTarget(id: String): Modifier = composed {
    DisposableEffect(id) { onDispose { AppTour.targets.remove(id) } }
    onGloballyPositioned { AppTour.targets[id] = it.boundsInWindow() }
}

/** The tour's dimmed screen, spotlight and cards. Put it last (on top) in the app's root. */
@Composable
fun AppTourOverlay() {
    val phase = AppTour.phase
    val reduced = LocalReducedMotion.current
    val haptics = rememberWoodHaptics()
    val density = LocalDensity.current
    var origin by remember { mutableStateOf(Offset.Zero) }
    val shown = phase != AppTour.Phase.Hidden
    val dim by animateFloatAsState(if (shown) 0.62f else 0f, if (reduced) snap() else tween(450), label = "tourDim")
    BackHandler(enabled = shown) { AppTour.close() }
    LaunchedEffect(AppTour.startRequested) {
        if (!AppTour.startRequested) return@LaunchedEffect
        delay(900) // Home has settled
        AppTour.startRequested = false
        AppTour.start()
    }
    if (dim <= 0.01f && !shown) return

    val touring = phase as? AppTour.Phase.Touring
    val step = touring?.let { AppTour.steps[it.step] }
    val target = step?.let { AppTour.targets[it.target] }?.translate(-origin)
    val pad = with(density) { 8.dp.toPx() }
    // The spotlight glides from one part to the next.
    val hole by animateRectAsState(
        target?.let { Rect(it.left - pad, it.top - pad, it.right + pad, it.bottom + pad) } ?: Rect.Zero,
        if (reduced) snap() else spring(dampingRatio = 0.82f, stiffness = 220f),
        label = "tourHole",
    )
    val ring = MaterialTheme.colorScheme.primary

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .onGloballyPositioned { origin = it.positionInWindow() }
            // The tour has the screen to itself: taps underneath don't go through.
            .pointerInput(Unit) { detectTapGestures { } },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val scrim = Path().apply {
                fillType = PathFillType.EvenOdd
                addRect(Rect(Offset.Zero, size))
                if (target != null && hole.width > 1f) addRoundRect(RoundRect(hole, CornerRadius(24.dp.toPx())))
            }
            drawPath(scrim, Color.Black.copy(alpha = dim))
            if (target != null && hole.width > 1f) {
                drawRoundRect(ring, hole.topLeft, hole.size, CornerRadius(24.dp.toPx()), style = Stroke(2.5.dp.toPx()))
            }
        }

        // "Want a quick look around?"
        AnimatedVisibility(
            visible = phase == AppTour.Phase.Offer,
            enter = fadeIn(tween(if (reduced) 0 else 250)) + scaleIn(if (reduced) snap() else spring(dampingRatio = 0.7f, stiffness = 380f), initialScale = 0.85f),
            exit = fadeOut(tween(if (reduced) 0 else 150)) + scaleOut(tween(if (reduced) 0 else 150), targetScale = 0.92f),
            modifier = Modifier.align(Alignment.Center).padding(24.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(32.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shadowElevation = 12.dp,
                modifier = Modifier.widthIn(max = 420.dp).semantics { paneTitle = "Take a tour" },
            ) {
                Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(56.dp)) {
                        Box(contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Explore, contentDescription = null) }
                    }
                    Text("Want a quick look around?", style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                    Text(
                        "We'll show you the parts of Woodimension that matter most. It takes under a minute.",
                        style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(onClick = { haptics.click(); AppTour.start() }, modifier = Modifier.fillMaxWidth()) { Text("Show me around") }
                    TextButton(onClick = { haptics.click(); AppTour.close() }) { Text("Not now") }
                    Text(
                        "You can start the tour any time from Profile.",
                        style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // The explanation, below the spotlight when it's in the top half of the screen, above it otherwise.
        if (touring != null && step != null && target != null) {
            val heightPx = with(density) { maxHeight.toPx() }
            val below = target.center.y < heightPx / 2f
            val gap = with(density) { 20.dp.toPx() }
            val offsetDp = with(density) { (if (below) hole.bottom + gap else heightPx - hole.top + gap).toDp() }
            TourCard(
                step = step,
                index = touring.step,
                modifier = Modifier
                    .align(if (below) Alignment.TopCenter else Alignment.BottomCenter)
                    .padding(horizontal = 20.dp)
                    .padding(top = if (below) offsetDp else 0.dp, bottom = if (below) 0.dp else offsetDp),
            )
        }
    }
}

@Composable
private fun TourCard(step: TourStep, index: Int, modifier: Modifier = Modifier) {
    val haptics = rememberWoodHaptics()
    val first = AppTour.isFirstShown(index)
    val last = AppTour.isLastShown(index)
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = 12.dp,
        modifier = modifier.widthIn(max = 460.dp).fillMaxWidth(),
    ) {
        Column(Modifier.padding(start = 22.dp, end = 12.dp, top = 18.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                "${AppTour.shownIndex(index)} of ${AppTour.shownCount()}",
                style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary,
            )
            Text(step.title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            Text(step.text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(end = 10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { haptics.click(); AppTour.close() }) { Text("Skip") }
                Spacer(Modifier.weight(1f))
                if (!first) TextButton(onClick = { haptics.tick(); AppTour.back() }) { Text("Back") }
                Button(onClick = { haptics.click(); AppTour.next() }) { Text(if (last) "Done" else "Next") }
            }
        }
    }
}

/**
 * Offers the tour on Home a couple of seconds after arriving, when [pending] (someone has just finished the
 * welcome tour). [onOffered] clears the flag, so it's offered once.
 */
@Composable
fun OfferTourOnce(pending: Boolean, onOffered: () -> Unit) {
    LaunchedEffect(pending) {
        if (!pending) return@LaunchedEffect
        delay(2_000)
        AppTour.offer()
        onOffered()
    }
}
