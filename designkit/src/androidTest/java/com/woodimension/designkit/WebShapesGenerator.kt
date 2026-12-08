package com.woodimension.designkit

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONObject
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.Locale

/**
 * Writes Material 3 Expressive's 35 shapes as SVG path data in a 0–1 box (shapes.json in the test app's files), for
 * the website's navigation pill. Run on the emulator, then copy the file to woodimension-web/src/data/m3eShapes.json.
 */
@RunWith(AndroidJUnit4::class)
class WebShapesGenerator {
    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    @Test
    fun write() {
        val shapes = with(MaterialShapes) {
            linkedMapOf(
                "circle" to Circle, "square" to Square, "slanted" to Slanted, "arch" to Arch, "fan" to Fan, "arrow" to Arrow,
                "semiCircle" to SemiCircle, "oval" to Oval, "pill" to Pill, "triangle" to Triangle, "diamond" to Diamond,
                "clamShell" to ClamShell, "pentagon" to Pentagon, "gem" to Gem, "sunny" to Sunny, "verySunny" to VerySunny,
                "cookie4" to Cookie4Sided, "cookie6" to Cookie6Sided, "cookie7" to Cookie7Sided, "cookie9" to Cookie9Sided,
                "cookie12" to Cookie12Sided, "ghostish" to Ghostish, "clover4" to Clover4Leaf, "clover8" to Clover8Leaf,
                "burst" to Burst, "softBurst" to SoftBurst, "boom" to Boom, "softBoom" to SoftBoom, "flower" to Flower,
                "puffy" to Puffy, "puffyDiamond" to PuffyDiamond, "pixelCircle" to PixelCircle, "pixelTriangle" to PixelTriangle,
                "bun" to Bun, "heart" to Heart,
            )
        }
        fun n(v: Float) = String.format(Locale.ROOT, "%.4f", v).trimEnd('0').trimEnd('.')
        val out = JSONObject()
        shapes.forEach { (name, polygon) ->
            val cubics = polygon.normalized().cubics
            val d = StringBuilder()
            cubics.forEachIndexed { i, c ->
                if (i == 0) d.append("M").append(n(c.anchor0X)).append(' ').append(n(c.anchor0Y))
                d.append("C").append(n(c.control0X)).append(' ').append(n(c.control0Y)).append(' ')
                    .append(n(c.control1X)).append(' ').append(n(c.control1Y)).append(' ')
                    .append(n(c.anchor1X)).append(' ').append(n(c.anchor1Y))
            }
            d.append('Z')
            out.put(name, d.toString())
        }
        File(InstrumentationRegistry.getInstrumentation().context.filesDir, "shapes.json").writeText(out.toString())
    }
}
