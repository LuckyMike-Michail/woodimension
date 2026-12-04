package com.woodimension.app.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.VectorPainter
import com.woodimension.app.data.model.PillAnimation
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * The capsule that travels between tabs for the Liquid, Hop and Magnet pill animations. The tabs report where they
 * are (window coordinates); the physics runs frame by frame only while something is moving, and the drawing reads
 * the results, so nothing recomposes while it moves.
 */
internal class PillTravel(count: Int) {
    /** Each tab's bounds in the window, kept up to date as the tabs grow and shrink. */
    val tabs = arrayOfNulls<Rect>(count)
    /** Window position of the inner (behind the icons) and outer (over the bar) drawing areas. */
    var inner = Offset.Zero
    var outer = Offset.Zero
    /** Bumped whenever a tab moves, so the drawing follows the tabs even when no physics is running. */
    var version by mutableIntStateOf(0)

    // ---- Bookkeeping while composing: which change is happening ----
    var composedIndex = -1
    var fromIndex = -1
    /** Hop and Magnet: how long the new tab waits before its own capsule grows (the traveller is on its way). */
    var arriveMs = 0L
    /** Magnet: the last change came from a swipe that already carried the capsule there. */
    var arrivedBySwipe = false

    // ---- Liquid: the blob's two ends ----
    var left by mutableFloatStateOf(Float.NaN)
    var right by mutableFloatStateOf(Float.NaN)
    var liquidRunning by mutableIntStateOf(0)

    // ---- Hop: the ball ----
    var ballX by mutableFloatStateOf(0f)
    var ballY by mutableFloatStateOf(0f)
    var ballScaleX by mutableFloatStateOf(1f)
    var ballScaleY by mutableFloatStateOf(1f)
    var ballAlpha by mutableFloatStateOf(0f)
    var ballIcon = -1
    /** 0..1 while the ball is in the air (the new tab's own icon hides: the ball carries it). */
    var flying by mutableFloatStateOf(0f)

    // ---- Magnet: the puck ----
    var puckX by mutableFloatStateOf(0f)
    var puckAlpha by mutableFloatStateOf(0f)
    var dragging = false

    fun rectIn(index: Int, origin: Offset): Rect? = tabs.getOrNull(index)?.translate(-origin)
    /** The capsule's height: a tab's icon sits in a circle this wide at its start. */
    var capsule = 0f

    /** Where a tab's icon is (the centre of the circle at the tab's start), across. */
    fun centreX(index: Int, origin: Offset): Float? = rectIn(index, origin)?.let { if (capsule > 0f) it.left + capsule / 2f else it.center.x }

    /** The tab whose centre is nearest [x] (inner coordinates). */
    fun nearest(x: Float): Int = tabs.indices.minByOrNull { i -> centreX(i, inner)?.let { abs(it - x) } ?: Float.MAX_VALUE } ?: 0

    /** Records a selection change while composing, and works out how long the traveller takes. */
    fun noteSelection(selected: Int, style: PillAnimation?) {
        if (selected == composedIndex) return
        fromIndex = composedIndex
        composedIndex = selected
        val hops = if (fromIndex < 0) 0 else abs(selected - fromIndex)
        arriveMs = when {
            fromIndex < 0 -> 0L
            style == PillAnimation.Hop -> hopMillis(hops)
            style == PillAnimation.Magnet && !arrivedBySwipe -> 300L
            else -> 0L
        }
    }

    companion object {
        fun hopMillis(hops: Int): Long = 300L + 70L * hops.coerceAtLeast(1)
    }
}

/** Integrates a damped spring by [dt] seconds: returns the new position and velocity. */
internal fun springStep(x: Float, v: Float, target: Float, stiffness: Float, damping: Float, dt: Float): Pair<Float, Float> {
    val c = 2f * damping * sqrt(stiffness)
    val a = -stiffness * (x - target) - c * v
    val nv = v + a * dt
    return (x + nv * dt) to nv
}

/** Liquid: the front races ahead on a stiff spring, the back follows on a soft one, until both settle. */
internal suspend fun runLiquid(travel: PillTravel, selected: Int) {
    val start = travel.rectIn(travel.fromIndex, travel.inner) ?: return
    if (travel.left.isNaN()) { travel.left = start.left; travel.right = start.right }
    var vl = 0f
    var vr = 0f
    var last = 0L
    var settledFrames = 0
    travel.liquidRunning++
    try {
        while (settledFrames < 6) {
            withFrameNanos { now ->
                val dt = if (last == 0L) 0.016f else ((now - last) / 1e9f).coerceIn(0.001f, 0.033f)
                last = now
                val t = travel.rectIn(selected, travel.inner) ?: return@withFrameNanos
                val forward = t.center.x > (travel.left + travel.right) / 2f
                // The end facing the new tab leads; the other trails.
                val (lk, ld) = if (forward) LiquidBack else LiquidFront
                val (rk, rd) = if (forward) LiquidFront else LiquidBack
                springStep(travel.left, vl, t.left, lk, ld, dt).let { (x, v) -> travel.left = x; vl = v }
                springStep(travel.right, vr, t.right, rk, rd, dt).let { (x, v) -> travel.right = x; vr = v }
                val still = abs(travel.left - t.left) < 0.5f && abs(travel.right - t.right) < 0.5f && abs(vl) < 8f && abs(vr) < 8f
                settledFrames = if (still) settledFrames + 1 else 0
            }
        }
    } finally {
        travel.liquidRunning--
        travel.left = Float.NaN
        travel.right = Float.NaN
    }
}

private val LiquidFront = 700f to 0.72f
private val LiquidBack = 200f to 0.5f

/** Draws the liquid capsule: a thinner neck while stretched, full round ends, settling into the plain capsule. */
internal fun DrawScope.drawLiquid(travel: PillTravel, selected: Int, height: Float, colour: Color) {
    travel.version // follow the tabs
    val t = travel.rectIn(selected, travel.inner) ?: return
    val running = travel.liquidRunning > 0 && !travel.left.isNaN()
    val l = if (running) travel.left else t.left
    val r = if (running) travel.right else t.right
    val cy = t.center.y
    val width = (r - l).coerceAtLeast(height)
    val stretch = ((width - t.width) / t.width.coerceAtLeast(1f)).coerceIn(0f, 1f)
    val neck = height * (1f - 0.42f * stretch)
    val forward = t.center.x >= (l + r) / 2f
    val frontR = height / 2f
    val backR = height / 2f * (1f - 0.3f * stretch)
    val path = Path().apply {
        addRoundRect(androidx.compose.ui.geometry.RoundRect(Rect(l, cy - neck / 2f, l + width, cy + neck / 2f), androidx.compose.ui.geometry.CornerRadius(neck / 2f)))
    }
    drawPath(path, colour)
    val leftR = if (forward) backR else frontR
    val rightR = if (forward) frontR else backR
    // Round ends, a little inside the blob's ends so they read as one drop.
    drawRoundRect(colour, Offset(l, cy - leftR), Size((leftR * 2f).coerceAtMost(width), leftR * 2f), androidx.compose.ui.geometry.CornerRadius(leftR))
    drawRoundRect(colour, Offset(l + width - (rightR * 2f).coerceAtMost(width), cy - rightR), Size((rightR * 2f).coerceAtMost(width), rightR * 2f), androidx.compose.ui.geometry.CornerRadius(rightR))
}

/** Hop: a ballistic arc (gravity) from the old tab to the new, then a squash on landing that springs back. */
internal suspend fun runHop(travel: PillTravel, selected: Int, capsule: Float, liftPx: Float) {
    val from = travel.rectIn(travel.fromIndex, travel.outer) ?: return
    val millis = PillTravel.hopMillis(abs(selected - travel.fromIndex))
    travel.ballIcon = selected
    travel.ballAlpha = 1f
    travel.ballScaleX = 1f
    travel.ballScaleY = 1f
    var start = 0L
    var t = 0f
    while (t < 1f) {
        withFrameNanos { now ->
            if (start == 0L) start = now
            t = ((now - start) / 1e6f / millis).coerceAtMost(1f)
            val to = travel.rectIn(selected, travel.outer) ?: return@withFrameNanos
            val fromX = from.left + capsule / 2f
            val toX = to.left + capsule / 2f
            // Even speed across, a parabola up and down: what gravity does to a thrown ball.
            travel.ballX = fromX + (toX - fromX) * t
            travel.ballY = to.center.y - 4f * liftPx * t * (1f - t)
            // Stretched along the flight while fast (take-off and landing), round at the top.
            val speed = abs(1f - 2f * t)
            travel.ballScaleX = 1f + 0.12f * speed
            travel.ballScaleY = 1f - 0.08f * speed
            travel.flying = 1f - t
        }
    }
    // Landing: squash wide and flat, spring back (the tab's own capsule grows out of it now).
    travel.flying = 0f
    var sx = 1.32f
    var vx = 0f
    var last = 0L
    var frames = 0
    while (frames < 40) {
        withFrameNanos { now ->
            val dt = if (last == 0L) 0.016f else ((now - last) / 1e9f).coerceIn(0.001f, 0.033f)
            last = now
            springStep(sx, vx, 1f, 520f, 0.32f, dt).let { (x, v) -> sx = x; vx = v }
            travel.ballScaleX = sx
            travel.ballScaleY = 2f - sx
            travel.ballAlpha = (1f - frames / 40f).coerceAtLeast(0f)
            frames++
        }
    }
    travel.ballAlpha = 0f
    travel.ballIcon = -1
}

/** Draws the hopping ball with the new tab's icon in it. */
internal fun DrawScope.drawHop(travel: PillTravel, capsule: Float, colour: Color, icon: VectorPainter?, iconPx: Float, iconColour: Color) {
    if (travel.ballAlpha <= 0f) return
    val cx = travel.ballX
    val cy = travel.ballY
    withTransform({ scale(travel.ballScaleX, travel.ballScaleY, Offset(cx, cy + capsule / 2f)) }) {
        drawCircle(colour.copy(alpha = colour.alpha * travel.ballAlpha), capsule / 2f, Offset(cx, cy))
        if (icon != null && travel.flying > 0f) {
            translate(cx - iconPx / 2f, cy - iconPx / 2f) {
                with(icon) { draw(Size(iconPx, iconPx), alpha = travel.ballAlpha, colorFilter = ColorFilter.tint(iconColour)) }
            }
        }
    }
}

/**
 * Magnet: from a tap, the puck is flicked towards the new tab, slows with friction, and the magnet pulls it in with
 * a soft snap. From a swipe, it starts at your finger with your finger's speed, and the magnet picks the nearest tab.
 * Returns the tab it snapped into.
 */
internal suspend fun runMagnet(
    travel: PillTravel,
    startX: Float,
    startVelocity: Float,
    target: (() -> Int)?,
    fixedTarget: Int,
    snapPx: Float,
    onSnap: () -> Unit,
): Int {
    var x = startX
    var v = startVelocity
    var last = 0L
    var settled = 0
    var clicked = false
    var chosen = fixedTarget
    travel.puckAlpha = 1f
    while (settled < 4) {
        withFrameNanos { now ->
            val dt = if (last == 0L) 0.016f else ((now - last) / 1e9f).coerceIn(0.001f, 0.033f)
            last = now
            // A swipe keeps choosing the nearest tab until it has slowed down.
            if (target != null && abs(v) > 300f) chosen = target()
            val tx = travel.centreX(chosen, travel.inner) ?: return@withFrameNanos
            val gap = tx - x
            val near = (1f - abs(gap) / snapPx).coerceIn(0f, 1f)
            // Friction everywhere; a weak pull from afar; a strong, well-damped magnet up close.
            val pull = 18f + 900f * near * near
            val drag = 4.5f + 28f * near * near
            v += (pull * gap - drag * v) * dt
            x += v * dt
            travel.puckX = x
            if (!clicked && abs(gap) < snapPx * 0.15f) { clicked = true; onSnap() }
            settled = if (abs(gap) < 0.5f && abs(v) < 6f) settled + 1 else 0
        }
    }
    travel.puckX = travel.centreX(chosen, travel.inner) ?: x
    // Hand over to the tab's own capsule.
    var fade = 1f
    while (fade > 0f) { withFrameNanos { fade -= 0.12f; travel.puckAlpha = fade.coerceAtLeast(0f) } }
    return chosen
}

internal fun DrawScope.drawPuck(travel: PillTravel, capsule: Float, centreY: Float, colour: Color) {
    if (travel.puckAlpha <= 0f) return
    drawCircle(colour.copy(alpha = colour.alpha * travel.puckAlpha), capsule / 2f, Offset(travel.puckX, centreY))
}

