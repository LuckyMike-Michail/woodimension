package com.woodimension.app.ui.ar

/** What one AR hit under the circle is (kept apart from ARCore so the choice can be tested). */
enum class SurfaceKind {
    /** A mapped, upward-facing surface (a table, shelf or the floor), hit inside the part mapped so far. */
    Tabletop,
    /** The same kind of surface, hit just beyond the part mapped so far: probably more of it, but not certain. */
    TabletopBeyond,
    /** A mapped wall, or the side of something. */
    Wall,
    /** A depth reading (or a feature point with an estimated surface): real, but its tilt is rough. */
    Depth,
    Other,
}

/**
 * [distance] in metres from the camera; [up] is how straight up the surface faces (1 = level, 0 = a wall);
 * [height] is the hit's height in the room, in metres (ARCore's world Y, which follows gravity).
 */
data class SurfaceHit(val kind: SurfaceKind, val distance: Float, val up: Float, val height: Float = 0f)

/**
 * How level a surface is from four points on it (left, right, above and below the circle): the up part of the
 * normal of the plane through them, from 0 (a wall) to 1 (level). Null if the points don't span a surface.
 */
fun levelness(left: FloatArray, right: FloatArray, top: FloatArray, bottom: FloatArray): Float? {
    val a = floatArrayOf(right[0] - left[0], right[1] - left[1], right[2] - left[2])
    val b = floatArrayOf(bottom[0] - top[0], bottom[1] - top[1], bottom[2] - top[2])
    val n = floatArrayOf(a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0])
    val len = kotlin.math.sqrt(n[0] * n[0] + n[1] * n[1] + n[2] * n[2])
    if (len < 1e-6f) return null
    return kotlin.math.abs(n[1]) / len
}

/**
 * Picks where the piece goes from the hits under the circle (nearest first, as ARCore lists them).
 *
 * The nearest real thing wins: a surface further back is hidden behind it, so the circle never drops through the
 * desk to the floor. A depth reading counts as a surface when a mapped level surface is at the same spot or the same
 * height, or when it's clearly level itself; otherwise the circle waits until ARCore is sure.
 */
object SpotPicker {
    sealed interface Pick {
        data class At(val index: Int) : Pick
        /** The nearest thing is a wall or the side of something. */
        data object Wall : Pick
        /** No surface yet (or not sure yet): keep moving the phone. */
        data object Nothing : Pick
    }

    /** Readings within this distance of a mapped surface are that surface. */
    const val SAME_SURFACE_M = 0.08f
    /** Readings within this height of a level surface lie on it. */
    const val SAME_HEIGHT_M = 0.04f
    /**
     * Closer than this, readings aren't reliable: very near the camera ARCore can map a surface that isn't there (seen
     * on a real desk: a "table" 12 cm above it). People hold the phone further away than this to look at a table.
     */
    const val MIN_DISTANCE_M = 0.2f
    /** A level surface less than this far below the camera isn't trusted as the table (see [MIN_DISTANCE_M]). */
    const val MIN_DROP_M = 0.18f
    /** A single reading this level (within about 30°) is a surface on its own. */
    const val DEPTH_UP = 0.85f
    /** A slope measured across the circle at least this level (within about 35°) is a surface. */
    const val FITTED_UP = 0.8f

    /**
     * [fittedUp]: how level the surface is, measured from readings a little left, right, above and below the
     * circle, or null when they couldn't be taken.
     */
    fun pick(hits: List<SurfaceHit>, fittedUp: Float? = null): Pick {
        val usable = hits.withIndex().filter { it.value.distance >= MIN_DISTANCE_M && it.value.kind != SurfaceKind.Other }
        // Level surfaces ARCore knows of along this line (mapped or just beyond), for matching heights.
        val levels = usable.filter { it.value.kind == SurfaceKind.Tabletop || it.value.kind == SurfaceKind.TabletopBeyond }.map { it.value.height }
        // A surface hit beyond its mapped part isn't something in the way: look past it.
        val first = usable.firstOrNull { it.value.kind != SurfaceKind.TabletopBeyond } ?: return Pick.Nothing
        val hit = first.value
        return when (hit.kind) {
            SurfaceKind.Tabletop -> Pick.At(first.index)
            SurfaceKind.Wall -> Pick.Wall
            else -> {
                val sameTable = usable.firstOrNull { it.value.kind == SurfaceKind.Tabletop && it.value.distance - hit.distance <= SAME_SURFACE_M }
                when {
                    sameTable != null -> Pick.At(sameTable.index)
                    levels.any { kotlin.math.abs(it - hit.height) <= SAME_HEIGHT_M } -> Pick.At(first.index)
                    (fittedUp ?: 0f) >= FITTED_UP || hit.up >= DEPTH_UP -> Pick.At(first.index)
                    else -> Pick.Nothing
                }
            }
        }
    }
}
