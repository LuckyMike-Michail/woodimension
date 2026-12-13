package com.woodimension.wear

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnState
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * The screens the ring moves between, left to right along the bottom of the watch: the phone app's tabs (Home,
 * Collection, Discover, Shop), with Settings in Profile's place. Orders open from Home, as on the phone.
 */
enum class RingDestination(val route: String, val label: String, val icon: ImageVector) {
    Home("home", "Home", Icons.Rounded.Home),
    Collection("pieces", "Collection", Icons.Rounded.Inventory2),
    Discover("discover", "Discover", Icons.Rounded.Explore),
    Shop("shop", "Shop", Icons.Rounded.Storefront),
    Settings("settings", "Settings", Icons.Rounded.Settings);

    /** The name shown at the top of the watch on this screen. */
    val screenTitle: String get() = when (this) { Collection -> "My collection"; else -> label }

    companion object {
        fun of(route: String?): RingDestination? = entries.firstOrNull { it.route == route }
    }
}

/** The ring's geometry, worked out once: pure, so it's tested on the computer. */
object RingGeometry {
    /** The ring covers this many degrees of the bottom of the screen (a compact half ring). */
    const val SWEEP = 120f
    /** Where each item sits, in degrees (0 = 3 o'clock, 90 = 6 o'clock), left to right. */
    fun angleOf(index: Int, count: Int = RingDestination.entries.size): Float {
        val step = SWEEP / count
        return 90f + SWEEP / 2 - step / 2 - index * step
    }
}

/**
 * A compact half ring floating along the bottom edge of the round screen, with one button per main screen. The
 * selected one sits in a bubble that moves along the ring in the chosen [RingStyle] (the phone's navigation bar
 * styles). It slides away while a list scrolls, and comes back once it stops. With Magnet, a finger can drag the
 * bubble along the ring and flick it into a tab.
 */
@Composable
fun RingNav(selected: RingDestination, visible: Boolean, onSelect: (RingDestination) -> Unit, modifier: Modifier = Modifier) {
    val reduce = LocalWatchReduceMotion.current
    val haptics = LocalHapticFeedback.current
    val colors = MaterialTheme.colorScheme
    val motion = LocalWatchMotion.current
    val performance = LocalWatchPerformance.current
    val border = LocalWatchBorder.current
    // Performance keeps the ring simple: a calm glide.
    val style = if (performance == WatchPerformance.Performance) RingStyle.Calm else LocalRingStyle.current
    val index = selected.ordinal
    val count = RingDestination.entries.size
    val step = RingGeometry.SWEEP / count
    val bubble = remember { RingBubbleState(RingGeometry.angleOf(index)) }
    val scope = rememberCoroutineScope()
    val job = remember { arrayOfNulls<Job>(1) }
    var pendingVelocity by remember { mutableFloatStateOf(Float.NaN) }
    // Like the phone's pill: the chosen tab sits on a new Material shape each time (a plain circle in Performance).
    val shapes = performance != WatchPerformance.Performance
    fun go(target: Float, velocity: Float = Float.NaN) {
        job[0]?.cancel()
        if (reduce) {
            bubble.angle = target; bubble.arrivals++
            if (shapes) { bubble.shape = WatchShapes.next(); bubble.shapeIn = 1f } else bubble.shapeIn = 0f
            return
        }
        job[0] = scope.launch {
            // The old shape melts back into a circle as it sets off, and the new one blooms once it has landed.
            val from = bubble.shapeIn
            val melt = launch { androidx.compose.animation.core.animate(from, 0f, animationSpec = tween(140)) { v, _ -> bubble.shapeIn = v } }
            bubble.travelTo(target, style, motion, step, velocity) { haptics.performHapticFeedback(HapticFeedbackType.SegmentTick) }
            melt.join()
            if (!shapes) return@launch
            bubble.shape = WatchShapes.next()
            androidx.compose.animation.core.animate(0f, 1f, animationSpec = motion.spring(0.55f, 380f)) { v, _ -> bubble.shapeIn = v }
        }
    }
    LaunchedEffect(index) {
        if (!bubble.dragging) go(RingGeometry.angleOf(index), pendingVelocity)
        pendingVelocity = Float.NaN
    }
    val shown by animateFloatAsState(if (visible) 1f else 0f, if (reduce) tween(0) else watchSpring(1f, Spring.StiffnessMedium), label = "ringShown")
    val painters = RingDestination.entries.map { rememberVectorPainter(it.icon) }
    BoxWithConstraints(modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val sizePx = with(density) { minOf(maxWidth, maxHeight).toPx() }
        val band = with(density) { 40.dp.toPx() }
        val edge = with(density) { 3.dp.toPx() }
        val iconPx = with(density) { 20.dp.toPx() }
        val centreRadius = sizePx / 2 - edge - band / 2
        val c = Offset(constraints.maxWidth / 2f, constraints.maxHeight / 2f)
        fun at(angle: Float) = Offset(c.x + centreRadius * cos(Math.toRadians(angle.toDouble())).toFloat(), c.y + centreRadius * sin(Math.toRadians(angle.toDouble())).toFloat())
        val slide = with(density) { 56.dp.toPx() } * (1f - shown)
        val outlineWidth = border?.let { with(density) { it.width.toPx() } } ?: 1.5f
        Box(Modifier.fillMaxSize().graphicsLayer { translationY = slide; alpha = shown }) {
            // The ring itself: a soft band with a thin edge (thicker with Button borders).
            Canvas(Modifier.fillMaxSize()) {
                val topLeft = Offset(c.x - centreRadius, c.y - centreRadius)
                val arcSize = Size(centreRadius * 2, centreRadius * 2)
                val start = 90f - RingGeometry.SWEEP / 2
                drawArc(border?.let { colors.outline } ?: colors.outlineVariant, start, RingGeometry.SWEEP, false, topLeft, arcSize, style = Stroke(band + outlineWidth * 2, cap = StrokeCap.Round))
                drawArc(colors.surfaceContainerHigh, start, RingGeometry.SWEEP, false, topLeft, arcSize, style = Stroke(band, cap = StrokeCap.Round))
                // The bubble behind the selected button.
                drawRingBubble(bubble, style, c, centreRadius, band * 0.92f, colors.primary, painters[index], iconPx, colors.onPrimary)
            }
            // As big as the ring allows: neighbouring stops are about 42 dp apart, so the buttons touch but don't overlap.
            val buttonSize = 42.dp
            val half = with(density) { (buttonSize / 2).toPx() }
            RingDestination.entries.forEachIndexed { i, d ->
                val p = at(RingGeometry.angleOf(i))
                val isSelected = i == index
                val pop = remember { Animatable(if (isSelected) 1.08f else 0.92f) }
                LaunchedEffect(isSelected, bubble.arrivals) {
                    val target = if (isSelected) 1.08f else 0.92f
                    when {
                        reduce -> pop.snapTo(target)
                        // Jelly: the icon pops as it's picked.
                        isSelected && style == RingStyle.Jelly && pop.value < 1f -> { pop.snapTo(0.68f); pop.animateTo(target, motion.spring(0.36f, 520f)) }
                        else -> pop.animateTo(target, motion.spring(0.5f, Spring.StiffnessMedium))
                    }
                }
                Box(
                    Modifier
                        .offset { IntOffset((p.x - half).roundToInt(), (p.y - half).roundToInt()) }
                        .size(buttonSize)
                        .clip(CircleShape)
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, enabled = visible) {
                            if (!isSelected) {
                                haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                onSelect(d)
                            }
                        }
                        .then(
                            // Only the bubble itself can be dragged: slides starting on the other icons are left to the
                            // watch's touch bezel, which scrolls when you slide around the edge of the screen.
                            if (style == RingStyle.Magnet && !reduce && isSelected) Modifier.pointerInput(visible, index) {
                                if (!visible) return@pointerInput
                                // Drag along the ring: the bubble follows the finger, then the magnet takes over.
                                var velocity = 0f
                                var lastAngle = 0f
                                var lastTime = 0L
                                val first = RingGeometry.angleOf(0)
                                val last = RingGeometry.angleOf(count - 1)
                                fun angleAt(pos: Offset): Float {
                                    val x = p.x - half + pos.x - c.x
                                    val y = p.y - half + pos.y - c.y
                                    return Math.toDegrees(atan2(y.toDouble(), x.toDouble())).toFloat().coerceIn(last, first)
                                }
                                detectDragGestures(
                                    onDragStart = { pos ->
                                        job[0]?.cancel()
                                        bubble.dragging = true
                                        lastAngle = angleAt(pos)
                                        lastTime = System.nanoTime()
                                        velocity = 0f
                                    },
                                    onDragEnd = {
                                        bubble.dragging = false
                                        val nearest = (0 until count).minBy { abs(RingGeometry.angleOf(it) - bubble.angle) }
                                        if (nearest == index) go(RingGeometry.angleOf(nearest), velocity)
                                        else { pendingVelocity = velocity; onSelect(RingDestination.entries[nearest]) }
                                    },
                                    onDragCancel = { bubble.dragging = false; go(RingGeometry.angleOf(index)) },
                                ) { change, _ ->
                                    change.consume()
                                    val a = angleAt(change.position)
                                    val now = System.nanoTime()
                                    val dt = ((now - lastTime) / 1e9f).coerceAtLeast(0.001f)
                                    velocity = velocity * 0.6f + (a - lastAngle) / dt * 0.4f
                                    lastAngle = a
                                    lastTime = now
                                    bubble.angle = a
                                }
                            } else Modifier,
                        )
                        .semantics {
                            role = Role.Tab
                            this.selected = isSelected
                            contentDescription = d.label
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        d.icon, contentDescription = null,
                        tint = if (isSelected) colors.onPrimary else colors.onSurfaceVariant,
                        modifier = Modifier.size(20.dp).graphicsLayer {
                            scaleX = pop.value; scaleY = pop.value
                            // Hop: the ball carries the new tab's icon while it flies.
                            alpha = if (isSelected && style == RingStyle.Hop && bubble.flying > 0f) 0f else 1f
                        },
                    )
                }
            }
        }
    }
}

/** Shows the ring while [state] is still, and hides it while it scrolls. */
@Composable
fun rememberRingVisible(state: TransformingLazyColumnState): Boolean {
    var visible by remember { mutableStateOf(true) }
    LaunchedEffect(state) {
        snapshotFlow { state.isScrollInProgress }.collectLatest { scrolling ->
            if (scrolling) visible = false else { delay(450); visible = true }
        }
    }
    return visible
}

/** The main tabs' shared ring: a tab's list tells it when to slide away (while scrolling). */
class RingHost {
    var visible by mutableStateOf(true)
}

val LocalRingHost = androidx.compose.runtime.staticCompositionLocalOf<RingHost?> { null }
