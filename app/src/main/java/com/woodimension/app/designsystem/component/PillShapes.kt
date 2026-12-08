package com.woodimension.app.designsystem.component

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.toPath
import kotlin.random.Random

/** A shape from a polygon in the unit square (normalized), stretched to the size it's drawn at. */
private class ExpressivePolygonShape(private val polygon: RoundedPolygon) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val path = polygon.toPath()
        path.transform(android.graphics.Matrix().apply { setScale(size.width, size.height) })
        return Outline.Generic(path.asComposePath())
    }
}

/** Material 3 Expressive's 35 shapes, for picking one at random (the selected tab in the navigation pill). */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
object PillShapes {
    val all: List<Shape> by lazy {
        listOf(
            MaterialShapes.Circle, MaterialShapes.Square, MaterialShapes.Slanted, MaterialShapes.Arch, MaterialShapes.Fan,
            MaterialShapes.Arrow, MaterialShapes.SemiCircle, MaterialShapes.Oval, MaterialShapes.Pill, MaterialShapes.Triangle,
            MaterialShapes.Diamond, MaterialShapes.ClamShell, MaterialShapes.Pentagon, MaterialShapes.Gem, MaterialShapes.Sunny,
            MaterialShapes.VerySunny, MaterialShapes.Cookie4Sided, MaterialShapes.Cookie6Sided, MaterialShapes.Cookie7Sided,
            MaterialShapes.Cookie9Sided, MaterialShapes.Cookie12Sided, MaterialShapes.Ghostish, MaterialShapes.Clover4Leaf,
            MaterialShapes.Clover8Leaf, MaterialShapes.Burst, MaterialShapes.SoftBurst, MaterialShapes.Boom, MaterialShapes.SoftBoom,
            MaterialShapes.Flower, MaterialShapes.Puffy, MaterialShapes.PuffyDiamond, MaterialShapes.PixelCircle,
            MaterialShapes.PixelTriangle, MaterialShapes.Bun, MaterialShapes.Heart,
        ).map { ExpressivePolygonShape(it.normalized()) }
    }

    private var last = -1

    /** A random shape, never the same one twice in a row. */
    fun next(): Shape {
        var i = Random.nextInt(all.size)
        if (i == last) i = (i + 1 + Random.nextInt(all.size - 1)) % all.size
        last = i
        return all[i]
    }
}
