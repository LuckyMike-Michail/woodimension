package com.woodimension.wear

import androidx.compose.animation.core.Spring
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
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Workspaces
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
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** The screens the ring moves between, left to right along the bottom of the watch. */
enum class RingDestination(val route: String, val label: String, val icon: ImageVector) {
    Home("home", "Home", Icons.Rounded.Home),
    Orders("orders", "Orders", Icons.Rounded.Workspaces),
    Collection("pieces", "Collection", Icons.Rounded.Inventory2),
    News("news", "News", Icons.Rounded.Newspaper),
    Settings("settings", "Settings", Icons.Rounded.Settings);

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
 * selected one sits in a bubble that springs along the ring. It slides away while a list scrolls, and comes back
 * once it stops.
 */
@Composable
fun RingNav(selected: RingDestination, visible: Boolean, onSelect: (RingDestination) -> Unit, modifier: Modifier = Modifier) {
    val reduce = LocalWatchReduceMotion.current
    val haptics = LocalHapticFeedback.current
    val colors = MaterialTheme.colorScheme
    val index = selected.ordinal
    val bubbleAngle by animateFloatAsState(
        RingGeometry.angleOf(index),
        if (reduce) tween(0) else watchSpring(0.62f, Spring.StiffnessMediumLow),
        label = "ringBubble",
    )
    val shown by animateFloatAsState(if (visible) 1f else 0f, if (reduce) tween(0) else watchSpring(1f, Spring.StiffnessMedium), label = "ringShown")
    BoxWithConstraints(modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val sizePx = with(density) { minOf(maxWidth, maxHeight).toPx() }
        val band = with(density) { 40.dp.toPx() }
        val edge = with(density) { 3.dp.toPx() }
        val centreRadius = sizePx / 2 - edge - band / 2
        val c = Offset(constraints.maxWidth / 2f, constraints.maxHeight / 2f)
        fun at(angle: Float) = Offset(c.x + centreRadius * cos(Math.toRadians(angle.toDouble())).toFloat(), c.y + centreRadius * sin(Math.toRadians(angle.toDouble())).toFloat())
        val slide = with(density) { 56.dp.toPx() } * (1f - shown)
        Box(Modifier.fillMaxSize().graphicsLayer { translationY = slide; alpha = shown }) {
            // The ring itself: a soft band with a thin edge.
            Canvas(Modifier.fillMaxSize()) {
                val topLeft = Offset(c.x - centreRadius, c.y - centreRadius)
                val arcSize = Size(centreRadius * 2, centreRadius * 2)
                val start = 90f - RingGeometry.SWEEP / 2
                drawArc(colors.outlineVariant, start, RingGeometry.SWEEP, false, topLeft, arcSize, style = Stroke(band + 3f, cap = StrokeCap.Round))
                drawArc(colors.surfaceContainerHigh, start, RingGeometry.SWEEP, false, topLeft, arcSize, style = Stroke(band, cap = StrokeCap.Round))
                // The bubble behind the selected button.
                drawCircle(colors.primary, radius = band * 0.46f, center = at(bubbleAngle))
            }
            val buttonSize = 36.dp
            val half = with(density) { (buttonSize / 2).toPx() }
            RingDestination.entries.forEachIndexed { i, d ->
                val p = at(RingGeometry.angleOf(i))
                val isSelected = i == index
                val scale by animateFloatAsState(if (isSelected) 1.08f else 0.92f, if (reduce) tween(0) else watchSpring(0.5f), label = "ringIcon$i")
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
                        modifier = Modifier.size(20.dp).graphicsLayer { scaleX = scale; scaleY = scale },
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
