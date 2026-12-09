package com.woodimension.wear

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.circle
import androidx.graphics.shapes.star
import com.woodimension.app.designsystem.shapes.DesignPolygons
import com.woodimension.app.designsystem.shapes.toPath
import kotlin.random.Random

/**
 * Material 3 Expressive-style shapes for the watch, built with androidx.graphics.shapes (the watch has no phone
 * Material 3 library, so these are drawn from the same kind of polygons). All are normalised to a 0..1 box.
 */
object WatchShapes {
    val Circle: RoundedPolygon by lazy { RoundedPolygon.circle(numVertices = 12).normalized() }

    /** Shapes for the ring's chosen tab: round enough to hold an icon. */
    val ring: List<RoundedPolygon> by lazy {
        listOf(
            RoundedPolygon.star(4, innerRadius = 0.8f, rounding = CornerRounding(0.3f)),   // 4-sided cookie
            RoundedPolygon.star(6, innerRadius = 0.82f, rounding = CornerRounding(0.25f)), // 6-sided cookie
            RoundedPolygon.star(7, innerRadius = 0.8f, rounding = CornerRounding(0.25f)),  // 7-sided cookie
            RoundedPolygon.star(9, innerRadius = 0.82f, rounding = CornerRounding(0.22f)), // 9-sided cookie
            RoundedPolygon.star(12, innerRadius = 0.85f, rounding = CornerRounding(0.18f)), // 12-sided cookie
            RoundedPolygon.star(4, innerRadius = 0.42f, rounding = CornerRounding(0.4f)),  // 4-leaf clover
            RoundedPolygon.star(8, innerRadius = 0.6f, rounding = CornerRounding(0.35f)),  // 8-leaf clover
            RoundedPolygon.star(8, innerRadius = 0.78f, rounding = CornerRounding(0.1f)),  // sunny
            RoundedPolygon.star(12, innerRadius = 0.8f, rounding = CornerRounding(0.06f)), // soft burst
            RoundedPolygon(5, rounding = CornerRounding(0.3f)),                             // pentagon
            RoundedPolygon(4, rounding = CornerRounding(0.35f)),                            // soft diamond
            RoundedPolygon(6, rounding = CornerRounding(0.3f)),                             // hexagon
            RoundedPolygon(3, rounding = CornerRounding(0.4f)),                             // soft triangle
            DesignPolygons.Flower,
            RoundedPolygon.circle(numVertices = 12),
        ).map { it.normalized() }
    }

    private var last = -1

    /** A random ring shape, never the same one twice in a row. */
    fun next(): Int {
        var i = Random.nextInt(ring.size)
        if (i == last) i = (i + 1 + Random.nextInt(ring.size - 1)) % ring.size
        last = i
        return i
    }

    private val morphs = HashMap<Int, Morph>()

    /** From a circle (0) into ring shape [index] (1). */
    fun morphTo(index: Int): Morph = morphs.getOrPut(index) { Morph(Circle, ring[index]) }

    fun morphPath(index: Int, progress: Float, bounds: Rect): Path = morphTo(index).asCubics(progress).toPath(bounds)

    /** The phone's badge outlines, by BadgeShape name. */
    fun badge(shape: String): RoundedPolygon = badges.getOrPut(shape) {
        when (shape) {
            "Cookie" -> RoundedPolygon.star(9, innerRadius = 0.82f, rounding = CornerRounding(0.22f))
            "Sunny" -> RoundedPolygon.star(8, innerRadius = 0.78f, rounding = CornerRounding(0.1f))
            "Clover" -> RoundedPolygon.star(4, innerRadius = 0.42f, rounding = CornerRounding(0.4f))
            "Flower" -> DesignPolygons.Flower
            "Burst" -> RoundedPolygon.star(12, innerRadius = 0.8f, rounding = CornerRounding(0.06f))
            "Hexagon" -> DesignPolygons.Hexagon
            else -> RoundedPolygon.circle(numVertices = 12)
        }.normalized()
    }
    private val badges = HashMap<String, RoundedPolygon>()

    /** The phone's badge colours (fill to mark), by BadgeTone name. */
    fun badgeColours(tone: String): Pair<Color, Color> = when (tone) {
        "Terracotta" -> Color(0xFFB96B42) to Color.White
        "Forest" -> Color(0xFF566B3D) to Color(0xFFFAF0E2)
        "Beige" -> Color(0xFFE8C49C) to Color(0xFF50301F)
        "Wood" -> Color(0xFF50301F) to Color(0xFFE8C49C)
        "Spruce" -> Color(0xFFF3E4BD) to Color(0xFF566B3D)
        else -> Color(0xFFEBD3AE) to Color(0xFFB96B42)
    }
}
