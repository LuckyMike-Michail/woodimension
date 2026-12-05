package com.woodimension.app.designsystem.shapes

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.Cubic
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.rectangle
import androidx.graphics.shapes.star
import kotlin.math.cos
import kotlin.math.sin

/** The rounded polygons that are Creative Studio outlines (the app's OrganicShapes uses these same ones). */
object DesignPolygons {
    val Flower: RoundedPolygon by lazy {
        RoundedPolygon.star(numVerticesPerRadius = 6, innerRadius = 0.64f, rounding = CornerRounding(0.28f)).normalized()
    }
    val Hexagon: RoundedPolygon by lazy {
        RoundedPolygon(numVertices = 6, rounding = CornerRounding(0.26f)).normalized()
    }
    val Squircle: RoundedPolygon by lazy {
        RoundedPolygon.rectangle(width = 2f, height = 2f, rounding = CornerRounding(0.65f, smoothing = 0.8f)).normalized()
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
