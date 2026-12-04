package com.woodimension.app.ui.ar

import kotlin.math.sqrt

/**
 * Keeps the placed piece still. ARCore keeps refining where the anchor is, by a few millimetres every frame (more in
 * dim light); passing every tiny correction on makes the piece shiver. Corrections smaller than [deadbandM] are
 * ignored; bigger ones (ARCore really re-measured the spot) are followed smoothly, a [follow] share per frame, instead
 * of jumping.
 */
class PieceSteadier(private val deadbandM: Float = 0.006f, private val follow: Float = 0.12f) {
    private var shown: FloatArray? = null
    private var moving = false

    /** The position to show for this frame's anchor position [target] (x, y, z in metres). */
    fun update(target: FloatArray): FloatArray {
        val current = shown ?: return target.copyOf().also { shown = it }
        val gap = distance(current, target)
        // Start following only past the deadband; once following, settle all the way in.
        if (!moving && gap < deadbandM) return current
        moving = gap > SETTLED_M
        val next = FloatArray(3) { i -> current[i] + (target[i] - current[i]) * follow }
        shown = if (moving) next else target.copyOf()
        return shown!!
    }

    fun reset() { shown = null; moving = false }

    private fun distance(a: FloatArray, b: FloatArray): Float {
        val dx = a[0] - b[0]; val dy = a[1] - b[1]; val dz = a[2] - b[2]
        return sqrt(dx * dx + dy * dy + dz * dz)
    }

    private companion object { const val SETTLED_M = 0.0005f }
}

/** How well lit the room is, from the camera picture's average brightness (0–255). */
enum class LightLevel { Good, Low, TooDark }

object LightMeter {
    /** Below this the tracking starts to wobble. */
    const val LOW = 70f
    /** Below this ARCore often loses the surface altogether. */
    const val TOO_DARK = 35f

    fun level(meanBrightness: Float): LightLevel = when {
        meanBrightness < TOO_DARK -> LightLevel.TooDark
        meanBrightness < LOW -> LightLevel.Low
        else -> LightLevel.Good
    }

    /** Average of every [step]-th pixel of a camera brightness (Y) plane. */
    fun mean(plane: java.nio.ByteBuffer, width: Int, height: Int, rowStride: Int, pixelStride: Int, step: Int = 8): Float {
        var sum = 0L
        var count = 0
        var y = 0
        while (y < height) {
            var x = 0
            while (x < width) {
                val i = y * rowStride + x * pixelStride
                if (i < plane.limit()) { sum += plane.get(i).toInt() and 0xFF; count++ }
                x += step
            }
            y += step
        }
        return if (count == 0) 0f else sum.toFloat() / count
    }
}
