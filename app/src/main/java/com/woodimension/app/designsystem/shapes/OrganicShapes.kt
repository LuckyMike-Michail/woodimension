package com.woodimension.app.designsystem.shapes

import androidx.compose.material3.MaterialShapes
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.Cubic
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.MutableCubic
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.circle
import androidx.graphics.shapes.rectangle
import androidx.graphics.shapes.star
import com.woodimension.app.data.model.BadgeShape
import kotlin.math.cos
import kotlin.math.sin

/**
 * Organic, Material 3 Expressive-style outlines built with androidx.graphics.shapes.
 * All polygons are normalised to a 0..1 box so they can be scaled to any size and morphed.
 */
object OrganicShapes {
    val Circle: RoundedPolygon by lazy { RoundedPolygon.circle(numVertices = 12).normalized() }
    val Cookie: RoundedPolygon by lazy {
        RoundedPolygon.star(numVerticesPerRadius = 9, innerRadius = 0.82f, rounding = CornerRounding(0.22f)).normalized()
    }
    val Sunny: RoundedPolygon by lazy {
        RoundedPolygon.star(numVerticesPerRadius = 8, innerRadius = 0.78f, rounding = CornerRounding(0.1f)).normalized()
    }
    val Clover: RoundedPolygon by lazy {
        RoundedPolygon.star(numVerticesPerRadius = 4, innerRadius = 0.42f, rounding = CornerRounding(0.4f)).normalized()
    }
    val Flower: RoundedPolygon by lazy {
        RoundedPolygon.star(numVerticesPerRadius = 6, innerRadius = 0.64f, rounding = CornerRounding(0.28f)).normalized()
    }
    val Burst: RoundedPolygon by lazy {
        RoundedPolygon.star(numVerticesPerRadius = 12, innerRadius = 0.8f, rounding = CornerRounding(0.06f)).normalized()
    }
    val Hexagon: RoundedPolygon by lazy {
        RoundedPolygon(numVertices = 6, rounding = CornerRounding(0.26f)).normalized()
    }
    val Pentagon: RoundedPolygon by lazy {
        RoundedPolygon(numVertices = 5, rounding = CornerRounding(0.3f)).normalized()
    }
    val Squircle: RoundedPolygon by lazy {
        RoundedPolygon.rectangle(width = 2f, height = 2f, rounding = CornerRounding(0.65f, smoothing = 0.8f)).normalized()
    }

    /** Material 3 Expressive's 8-leaf clover: eight soft, fully rounded lobes. */
    val Clover8Leaf: RoundedPolygon by lazy { MaterialShapes.Clover8Leaf.normalized() }

    /**
     * Round-ish shapes that can turn without a corner swinging outside their box (cookies, clovers, suns, flowers),
     * for the logo mark that spins on Home.
     */
    val Spinnable: List<RoundedPolygon> by lazy {
        listOf(
            MaterialShapes.Cookie4Sided, MaterialShapes.Cookie6Sided, MaterialShapes.Cookie7Sided, MaterialShapes.Cookie9Sided,
            MaterialShapes.Cookie12Sided, MaterialShapes.Clover4Leaf, MaterialShapes.Clover8Leaf, MaterialShapes.Sunny,
            MaterialShapes.VerySunny, MaterialShapes.Flower, MaterialShapes.Puffy, MaterialShapes.SoftBurst,
            MaterialShapes.Circle, MaterialShapes.Pentagon,
        ).map { it.normalized() }
    }

    /** Shapes with room for a letter in the middle, for the Profile avatar (it doesn't turn, so corners are fine). */
    val Avatar: List<RoundedPolygon> by lazy {
        Spinnable + listOf(
            MaterialShapes.Pill, MaterialShapes.Slanted, MaterialShapes.Oval, MaterialShapes.Square, MaterialShapes.Gem,
            MaterialShapes.Diamond, MaterialShapes.Bun, MaterialShapes.PuffyDiamond,
        ).map { it.normalized() }
    }

    fun forBadge(shape: BadgeShape): RoundedPolygon = when (shape) {
        BadgeShape.Cookie -> Cookie
        BadgeShape.Sunny -> Sunny
        BadgeShape.Clover -> Clover
        BadgeShape.Flower -> Flower
        BadgeShape.Burst -> Burst
        BadgeShape.Hexagon -> Hexagon
    }
}

/** Builds a Compose [Path] from normalised cubics, scaled into [bounds] and optionally rotated. */
fun List<Cubic>.toPath(bounds: Rect, rotationDegrees: Float = 0f, path: Path = Path()): Path {
    path.reset()
    if (isEmpty()) return path
    val radians = Math.toRadians(rotationDegrees.toDouble())
    val cosA = cos(radians).toFloat()
    val sinA = sin(radians).toFloat()
    fun x(px: Float, py: Float): Float {
        val dx = px - 0.5f
        val dy = py - 0.5f
        return bounds.left + (0.5f + dx * cosA - dy * sinA) * bounds.width
    }
    fun y(px: Float, py: Float): Float {
        val dx = px - 0.5f
        val dy = py - 0.5f
        return bounds.top + (0.5f + dx * sinA + dy * cosA) * bounds.height
    }
    val first = first()
    path.moveTo(x(first.anchor0X, first.anchor0Y), y(first.anchor0X, first.anchor0Y))
    for (c in this) {
        path.cubicTo(
            x(c.control0X, c.control0Y), y(c.control0X, c.control0Y),
            x(c.control1X, c.control1Y), y(c.control1X, c.control1Y),
            x(c.anchor1X, c.anchor1Y), y(c.anchor1X, c.anchor1Y),
        )
    }
    path.close()
    return path
}

fun RoundedPolygon.toPath(bounds: Rect, rotationDegrees: Float = 0f): Path = cubics.toPath(bounds, rotationDegrees)

fun Morph.toPath(progress: Float, bounds: Rect, rotationDegrees: Float = 0f): Path =
    asCubics(progress).toPath(bounds, rotationDegrees)

// Reused by the allocation-free overload below. Drawing always happens on the main thread.
private val scratchCubic = MutableCubic()

/**
 * Allocation-free version for shapes that morph every frame: rebuilds the outline into
 * [path] (reused between frames) instead of creating new lists and paths each time.
 */
fun Morph.toPath(progress: Float, bounds: Rect, path: Path): Path {
    path.rewind()
    var first = true
    forEachCubic(progress, scratchCubic) { c ->
        if (first) {
            path.moveTo(bounds.left + c.anchor0X * bounds.width, bounds.top + c.anchor0Y * bounds.height)
            first = false
        }
        path.cubicTo(
            bounds.left + c.control0X * bounds.width, bounds.top + c.control0Y * bounds.height,
            bounds.left + c.control1X * bounds.width, bounds.top + c.control1Y * bounds.height,
            bounds.left + c.anchor1X * bounds.width, bounds.top + c.anchor1Y * bounds.height,
        )
    }
    path.close()
    return path
}

/** A Compose [Shape] for a static organic polygon. */
class OrganicShape(
    private val polygon: RoundedPolygon,
    private val rotationDegrees: Float = 0f,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Generic(polygon.toPath(Rect(0f, 0f, size.width, size.height), rotationDegrees))
}

/** A Compose [Shape] that morphs between two polygons; animate [progress] for shape morphing. */
class MorphShape(
    private val morph: Morph,
    private val progress: Float,
    private val rotationDegrees: Float = 0f,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Generic(morph.toPath(progress, Rect(0f, 0f, size.width, size.height), rotationDegrees))
}

/** Remembers which shape each screen showed last, so the next visit never repeats it. */
object FreshShape {
    private val last = HashMap<String, RoundedPolygon>()

    /** A random shape from [from], different from the one [key] showed last time (when there's a choice). */
    fun pick(key: String, from: List<RoundedPolygon>): RoundedPolygon {
        val previous = last[key]
        val choices = if (from.size > 1) from.filter { it !== previous } else from
        return choices.random().also { last[key] = it }
    }
}

/**
 * A different shape every time this screen (or the part of it holding the mark) appears: it is chosen when the content
 * enters the screen and kept until it leaves, so it doesn't change while you look at it.
 */
@androidx.compose.runtime.Composable
fun rememberFreshShape(key: String, from: List<RoundedPolygon>): RoundedPolygon =
    androidx.compose.runtime.remember { FreshShape.pick(key, from) }
