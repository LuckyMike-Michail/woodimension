package com.woodimension.app.ui.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.navigation.NavDestination
import androidx.navigation.NavHostController
import com.woodimension.app.data.model.PageTransition
import com.woodimension.app.ui.navigation.TopLevelDestination
import com.woodimension.app.ui.navigation.isTopLevel
import com.woodimension.app.ui.navigation.navigateToTopLevel
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Swipe between tabs (Appearance › Navigation bar): a sideways swipe on a tab's screen moves to the next tab in the
 * chosen page transition, following the finger, and only finishes when you let go.
 *
 * The next tab only exists once it's opened, so when a swipe starts the current tab is kept as a picture, the next tab
 * is opened underneath without an animation, and the finger moves both. Letting go past halfway (or with a flick)
 * finishes; otherwise the original tab is opened again under the picture and the picture slides back, so nothing jumps.
 */
object TabSwipe {
    /** While a swipe is in progress: the tab you started on, so the bar and title stay on it until you let go. */
    var held by mutableStateOf<NavDestination?>(null)
    /** Set while the swipe opens a tab, so the nav host changes it without its own animation. Read once per change. */
    @Volatile var instant: Boolean = false
}

@Composable
fun TabSwipeHost(
    navController: NavHostController,
    enabled: Boolean,
    style: PageTransition,
    content: @Composable (Modifier) -> Unit,
) {
    if (!enabled) { content(Modifier); return }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val scope = rememberCoroutineScope()
    val layer = rememberGraphicsLayer()
    var picture by remember { mutableStateOf<ImageBitmap?>(null) }
    val progress = remember { Animatable(0f) }
    // 1 = going to the tab on the right, -1 = to the left.
    var direction by remember { mutableStateOf(1) }
    val cardOnTop = style == PageTransition.CardSwipe

    fun currentTab(): TopLevelDestination? {
        val d = navController.currentBackStackEntry?.destination
        return TopLevelDestination.entries.firstOrNull { d.isTopLevel(it) }
    }

    val gestures = Modifier.pointerInput(style, rtl) {
        val slop = viewConfiguration.touchSlop
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val from = currentTab() ?: return@awaitEachGesture
            if (picture != null || progress.isRunning) return@awaitEachGesture
            var dx = 0f
            var dy = 0f
            var started = false
            val tracker = VelocityTracker()
            tracker.addPosition(down.uptimeMillis, down.position)
            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) {
                    if (started) {
                        val velocity = tracker.calculateVelocity().x * (if (rtl) -1 else 1)
                        val flick = -velocity * direction > 900f
                        val finish = progress.value > 0.5f || (flick && progress.value > 0.08f)
                        scope.launch {
                            if (finish) {
                                TabSwipe.held = null
                                progress.animateTo(1f, spring(dampingRatio = 0.86f, stiffness = 320f))
                            } else {
                                progress.animateTo(0f, spring(dampingRatio = 0.9f, stiffness = 380f))
                                // Back to the tab you started on, under the picture, then the picture goes.
                                TabSwipe.instant = true
                                navController.navigateToTopLevel(from)
                                withFrameNanos { }
                                withFrameNanos { }
                                TabSwipe.instant = false
                                TabSwipe.held = null
                            }
                            picture = null
                            progress.snapTo(0f)
                        }
                    }
                    break
                }
                tracker.addPosition(change.uptimeMillis, change.position)
                val delta = change.positionChange()
                if (!started) {
                    // Something inside (a row of cards, the Studio preview) took this swipe.
                    if (change.isConsumed) break
                    dx += delta.x
                    dy += delta.y
                    if (abs(dy) > slop) break
                    if (abs(dx) > slop * 1.5f && abs(dx) > abs(dy) * 2f) {
                        val forward = (dx < 0) != rtl
                        val to = TopLevelDestination.entries.getOrNull(from.ordinal + if (forward) 1 else -1) ?: break
                        direction = if (forward) 1 else -1
                        started = true
                        TabSwipe.held = navController.currentBackStackEntry?.destination
                        scope.launch {
                            // Keep the current tab as a picture, then open the next one underneath, without its animation.
                            picture = layer.toImageBitmap()
                            TabSwipe.instant = true
                            navController.navigateToTopLevel(to)
                            withFrameNanos { }
                            withFrameNanos { }
                            TabSwipe.instant = false
                        }
                    }
                } else {
                    change.consume()
                    val moved = (dx + delta.x).also { dx = it }
                    val fraction = (-moved * direction * (if (rtl) -1 else 1) / size.width).coerceIn(0f, 1f)
                    scope.launch { progress.snapTo(fraction) }
                }
            }
        }
    }

    Box(Modifier.fillMaxSize().then(gestures)) {
        val leaving: @Composable () -> Unit = {
            picture?.let { bmp ->
                Image(
                    bmp, contentDescription = null, contentScale = ContentScale.FillBounds,
                    modifier = Modifier.fillMaxSize().graphicsLayer { swipeLook(style, progress.value, direction) },
                )
            }
        }
        if (!cardOnTop) leaving()
        content(
            Modifier
                .graphicsLayer { if (picture != null) swipeLook(style, progress.value - 1f, direction) }
                // Always drawn through a layer, so a swipe can keep the tab as a picture the moment it starts.
                .drawWithContent {
                    layer.record { this@drawWithContent.drawContent() }
                    drawLayer(layer)
                },
        )
        if (cardOnTop) leaving()
    }
}

/**
 * How a page looks part-way through a swipe between tabs, in [style]. [e] runs from -1 (the next tab, not in yet)
 * through 0 (showing) to 1 (the old tab, gone); [direction] is 1 towards the tab on the right. The pages move with
 * the finger: a swipe to the left brings in the tab on the right.
 */
fun GraphicsLayerScope.swipeLook(style: PageTransition, e: Float, direction: Int) {
    val w = size.width
    val h = size.height
    val entering = e < 0f
    val p = -e
    val q = e
    fun fade(x: Float) = x.coerceIn(0f, 1f)
    when (style) {
        PageTransition.Slide -> if (entering) translationX = direction * w * p else translationX = -direction * w * q
        PageTransition.Fade -> alpha = if (entering) fade(1f - p) else fade(1f - q)
        PageTransition.Zoom -> if (entering) { scaleX = 1f - 0.12f * p; scaleY = scaleX; alpha = fade(1f - p) }
        else { scaleX = 1f + 0.06f * q; scaleY = scaleX; alpha = fade(1f - q * 1.3f) }
        PageTransition.CardSwipe -> if (entering) { scaleX = 1f - 0.06f * p; scaleY = scaleX; alpha = fade(1f - 0.5f * p) }
        else {
            // The top card goes with the finger, tilting as if held at the bottom.
            transformOrigin = TransformOrigin(0.5f, 1.4f)
            translationX = -direction * w * 1.15f * q
            rotationZ = -direction * 14f * q
        }
        PageTransition.DepthStack -> if (entering) translationX = direction * w * p
        else { scaleX = 1f - 0.1f * q; scaleY = scaleX; alpha = fade(1f - 0.6f * q) }
        PageTransition.Expand -> if (entering) {
            scaleX = (1f - 0.85f * p).coerceAtLeast(0.05f); scaleY = scaleX
            alpha = fade((1f - p) * 2f)
            clip = true
            shape = RoundedCornerShape(percent = (14 * p).coerceIn(0f, 14f).toInt())
        } else { scaleX = 1f - 0.08f * q; scaleY = scaleX; alpha = fade(1f - 0.7f * q) }
        PageTransition.Living -> if (entering) { translationY = -h * 0.12f * p; alpha = fade(1f - p * 1.5f) }
        else alpha = fade(1f - q * 1.6f)
    }
}
