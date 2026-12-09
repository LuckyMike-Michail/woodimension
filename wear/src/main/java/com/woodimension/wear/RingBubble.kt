package com.woodimension.wear

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.VectorPainter
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * The ring's bubble for each [RingStyle], worked out in degrees around the ring (the phone's pill does the same in
 * pixels along a straight bar, ui/PillTravel.kt). The physics runs frame by frame only while it moves; drawing reads
 * the values, so nothing recomposes while it moves.
 */
class RingBubbleState(startAngle: Float) {
    /** Where the bubble's centre is (degrees, 90 = the bottom of the screen). */
    var angle by mutableFloatStateOf(startAngle)
    /** Liquid: the two ends, while flowing (NaN when settled). */
    var back by mutableFloatStateOf(Float.NaN)
    var front by mutableFloatStateOf(Float.NaN)
    /** Jelly: how far it stretches along the ring (0 = round). */
    var stretch by mutableFloatStateOf(0f)
    /** Hop: how far it is lifted off the ring towards the middle (0..1), and its squash. */
    var lift by mutableFloatStateOf(0f)
    var alongScale by mutableFloatStateOf(1f)
    var acrossScale by mutableFloatStateOf(1f)
    /** Hop: 1 while in the air (it carries the new tab's icon). */
    var flying by mutableFloatStateOf(0f)
    /** Bumped when a change starts, so the new tab's icon can pop. */
    var arrivals by mutableIntStateOf(0)
    /** Magnet: being dragged by a finger. */
    var dragging = false
    /** The shape the bubble settles into (an index in WatchShapes.ring; -1 = a plain circle). */
    var shape by mutableIntStateOf(-1)
    /** How far it has turned from a circle into [shape], 0..1. */
    var shapeIn by mutableFloatStateOf(0f)
}

/** Integrates a damped spring by [dt] seconds: the new position and velocity. */
internal fun springStep(x: Float, v: Float, target: Float, stiffness: Float, damping: Float, dt: Float): Pair<Float, Float> {
    val c = 2f * damping * sqrt(stiffness)
    val a = -stiffness * (x - target) - c * v
    val nv = v + a * dt
    return (x + nv * dt) to nv
}

/** Calls [step] with the time since the last frame (seconds) until it returns true. */
private suspend inline fun frames(crossinline step: (Float) -> Boolean) {
    var last = 0L
    var done = false
    while (!done) {
        withFrameNanos { now ->
            val dt = if (last == 0L) 0.016f else ((now - last) / 1e9f).coerceIn(0.001f, 0.033f)
            last = now
            done = step(dt)
        }
    }
}

/**
 * Moves the bubble to [target] (degrees) in [style]. [motion] carries the strength and performance settings;
 * [stepDegrees] is the distance between two tabs. [onSnap] fires once when Magnet clicks into place.
 */
suspend fun RingBubbleState.travelTo(
    target: Float, style: RingStyle, motion: WatchMotion, stepDegrees: Float, startVelocity: Float = Float.NaN, onSnap: () -> Unit = {},
) {
    arrivals++
    val from = angle
    if (abs(target - from) < 0.01f) { angle = target; return }
    val k = motion.speed
    fun d(base: Float) = (base + motion.dampingShift).coerceIn(0.3f, 1f)
    when (style) {
        RingStyle.Calm, RingStyle.Bouncy, RingStyle.Jelly -> {
            val (stiff, damp) = when (style) {
                RingStyle.Calm -> 380f to 0.95f
                RingStyle.Bouncy -> 420f to 0.55f
                else -> 420f to 0.5f
            }
            var v = 0f
            var still = 0
            frames { dt ->
                springStep(angle, v, target, stiff * k, d(damp), dt).let { (x, nv) -> angle = x; v = nv }
                // Jelly stretches along the ring with speed (degrees per second), up to 70 % longer.
                stretch = if (style == RingStyle.Jelly) (abs(v) * 0.0022f).coerceAtMost(0.7f) else 0f
                still = if (abs(angle - target) < 0.05f && abs(v) < 2f) still + 1 else 0
                still >= 4
            }
            angle = target
            stretch = 0f
        }
        RingStyle.Liquid -> {
            if (back.isNaN()) { back = from; front = from }
            var vb = 0f
            var vf = 0f
            var still = 0
            frames { dt ->
                springStep(front, vf, target, 700f * k, d(0.72f), dt).let { (x, v) -> front = x; vf = v }
                springStep(back, vb, target, 200f * k, d(0.5f), dt).let { (x, v) -> back = x; vb = v }
                angle = (front + back) / 2f
                still = if (abs(front - target) < 0.05f && abs(back - target) < 0.05f && abs(vf) < 2f && abs(vb) < 2f) still + 1 else 0
                still >= 4
            }
            angle = target
            back = Float.NaN
            front = Float.NaN
        }
        RingStyle.Hop -> {
            val hops = (abs(target - from) / stepDegrees).coerceAtLeast(1f)
            val millis = (300f + 70f * hops) / k
            var elapsed = 0f
            flying = 1f
            frames { dt ->
                elapsed += dt * 1000f
                val t = (elapsed / millis).coerceAtMost(1f)
                // Even speed around the ring, a parabola off it: a thrown ball.
                angle = from + (target - from) * t
                lift = 4f * t * (1f - t)
                val speed = abs(1f - 2f * t)
                alongScale = 1f + 0.12f * speed
                acrossScale = 1f - 0.08f * speed
                t >= 1f
            }
            flying = 0f
            lift = 0f
            // Landing: squash wide and flat, then spring back.
            var sx = 1.32f
            var vx = 0f
            var still = 0
            frames { dt ->
                springStep(sx, vx, 1f, 560f * k, d(0.42f), dt).let { (x, v) -> sx = x; vx = v }
                alongScale = sx
                acrossScale = 2f - sx
                still = if (abs(sx - 1f) < 0.003f && abs(vx) < 0.05f) still + 1 else 0
                still >= 4
            }
            alongScale = 1f
            acrossScale = 1f
        }
        RingStyle.Magnet -> {
            // From a tap: flicked towards the new tab, slowed by friction, pulled in by the magnet with a soft snap.
            var x = from
            var v = if (startVelocity.isNaN()) sign(target - from) * (abs(target - from) * 5f).coerceAtMost(420f) else startVelocity
            var still = 0
            var clicked = false
            frames { dt ->
                val gap = target - x
                val near = (1f - abs(gap) / stepDegrees).coerceIn(0f, 1f)
                val pull = (18f + 900f * near * near) * k
                val drag = 4.5f + 28f * near * near + motion.dampingShift * 20f
                v += (pull * gap - drag * v) * dt
                x += v * dt
                angle = x
                if (!clicked && abs(gap) < stepDegrees * 0.15f) { clicked = true; onSnap() }
                still = if (abs(gap) < 0.05f && abs(v) < 1.5f) still + 1 else 0
                still >= 4
            }
            angle = target
        }
    }
}

/** Where a point at [angle] degrees on a circle of [radius] around [centre] is. */
fun pointOn(centre: Offset, radius: Float, angle: Float): Offset {
    val r = Math.toRadians(angle.toDouble())
    return Offset(centre.x + radius * cos(r).toFloat(), centre.y + radius * sin(r).toFloat())
}

/**
 * Draws the bubble on a ring around [centre] with [radius] (the middle of the band), [size] across. Hop also draws
 * [icon] (the new tab's) in the ball while it flies.
 */
fun DrawScope.drawRingBubble(
    state: RingBubbleState, style: RingStyle, centre: Offset, radius: Float, size: Float, colour: Color,
    icon: VectorPainter? = null, iconPx: Float = 0f, iconColour: Color = Color.Unspecified,
) {
    val r = size / 2f
    val degPerPx = (180f / Math.PI.toFloat()) / radius
    val topLeft = Offset(centre.x - radius, centre.y - radius)
    val arcSize = Size(radius * 2, radius * 2)
    when {
        style == RingStyle.Liquid && !state.back.isNaN() -> {
            val a = minOf(state.back, state.front)
            val b = maxOf(state.back, state.front)
            val spanDeg = b - a
            val stretchAmount = (spanDeg / (r * 4f * degPerPx)).coerceIn(0f, 1f)
            val neck = size * (1f - 0.42f * stretchAmount)
            if (spanDeg > 0.01f) drawArc(colour, a, spanDeg, false, topLeft, arcSize, style = Stroke(neck, cap = StrokeCap.Round))
            // Round ends: the front full size, the back a little smaller.
            drawCircle(colour, r, pointOn(centre, radius, state.front))
            drawCircle(colour, r * (1f - 0.3f * stretchAmount), pointOn(centre, radius, state.back))
        }
        style == RingStyle.Jelly && state.stretch > 0.01f -> {
            // A capsule bent along the ring: longer, and a little thinner, the faster it goes.
            val half = r * (1f + state.stretch) * degPerPx - r * degPerPx
            val thick = size * (1f - 0.25f * state.stretch)
            drawArc(colour, state.angle - half, half * 2f, false, topLeft, arcSize, style = Stroke(thick, cap = StrokeCap.Round))
        }
        style == RingStyle.Hop && (state.flying > 0f || state.lift > 0.001f || abs(state.alongScale - 1f) > 0.01f || abs(state.acrossScale - 1f) > 0.01f) -> {
            // Lifted off the ring towards the middle, squashed along/across its path.
            val lifted = radius - state.lift * size * 1.1f
            val p = pointOn(centre, lifted, state.angle)
            rotate(state.angle + 90f, p) {
                scale(state.alongScale, state.acrossScale, p) { drawCircle(colour, r, p) }
            }
            if (icon != null && state.flying > 0f) {
                translate(p.x - iconPx / 2f, p.y - iconPx / 2f) {
                    with(icon) { draw(Size(iconPx, iconPx), colorFilter = ColorFilter.tint(iconColour)) }
                }
            }
        }
        else -> {
            val p = pointOn(centre, radius, state.angle)
            if (state.shape >= 0 && state.shapeIn > 0.01f) {
                // Settled: the circle turns into this tab's shape (a little bigger, so pointed shapes still hold the icon).
                val grow = 1f + 0.08f * state.shapeIn.coerceIn(0f, 1.2f)
                val s = r * grow
                drawPath(WatchShapes.morphPath(state.shape, state.shapeIn.coerceIn(0f, 1f), androidx.compose.ui.geometry.Rect(p.x - s, p.y - s, p.x + s, p.y + s)), colour)
            } else drawCircle(colour, r, p)
        }
    }
}
