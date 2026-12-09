package com.woodimension.app.ui.collection

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Dust in the lamp's beam: where each speck starts (fractions), how big it is and how it drifts. */
class Speck(val x: Float, val y: Float, val radiusDp: Float, val speed: Float, val phase: Float)

object ShelfDust {
    fun make(): List<Speck> {
        val r = kotlin.random.Random(11)
        return List(64) { Speck(r.nextFloat(), r.nextFloat(), 0.9f + r.nextFloat() * 1.3f, 0.15f + r.nextFloat() * 0.35f, r.nextFloat() * 6.28f) }
    }
}

/**
 * A pendant lamp at the top middle, swaying very slightly, with a warm cone of light falling down over the shelves
 * (brightest under the lamp, softer at the sides and further down), and specks of dust floating slowly through the
 * beam, glinting where the light is strongest. Shared by the phone's shelf and the watch's.
 */
fun androidx.compose.ui.graphics.drawscope.DrawScope.drawShelfLamp(t: Float, dust: List<Speck>) {
    val unit = 1.dp.toPx()
    val w = size.width
    val h = size.height
    val warm = Color(0xFFFFE3A3)
    // A gentle sway, as if the lamp hangs on its cord.
    val sway = kotlin.math.sin(t * 0.8f) * 1.6f
    val pivot = Offset(w / 2f, 0f)
    val cord = 30 * unit
    val swayRad = Math.toRadians(sway.toDouble()).toFloat()
    val lampTop = Offset(pivot.x + kotlin.math.sin(swayRad) * cord, kotlin.math.cos(swayRad) * cord)
    val shadeH = 16 * unit
    val shadeTopW = 12 * unit
    val shadeBottomW = 40 * unit
    val mouth = Offset(lampTop.x + kotlin.math.sin(swayRad) * shadeH, lampTop.y + shadeH)

    // The beam: a cone from the lamp's mouth to the bottom, a soft warm glow that fades with distance.
    val spread = w * 0.48f
    val beam = androidx.compose.ui.graphics.Path().apply {
        moveTo(mouth.x - shadeBottomW / 2f, mouth.y)
        lineTo(mouth.x + shadeBottomW / 2f, mouth.y)
        lineTo(mouth.x + spread + kotlin.math.sin(swayRad) * h, h)
        lineTo(mouth.x - spread + kotlin.math.sin(swayRad) * h, h)
        close()
    }
    drawPath(beam, Brush.verticalGradient(listOf(warm.copy(alpha = 0.40f), warm.copy(alpha = 0.16f), warm.copy(alpha = 0.05f)), startY = mouth.y, endY = h))
    // A brighter core straight down, and a pool of light where it lands.
    drawPath(beam, Brush.horizontalGradient(listOf(Color.Transparent, warm.copy(alpha = 0.10f), Color.Transparent), startX = mouth.x - spread, endX = mouth.x + spread))
    drawCircle(Brush.radialGradient(listOf(warm.copy(alpha = 0.22f), Color.Transparent), Offset(mouth.x, h * 0.55f), w * 0.45f), w * 0.45f, Offset(mouth.x, h * 0.55f))

    // Dust: drifts slowly sideways and down, wraps around, and shows only inside the beam (brightest near its middle).
    dust.forEach { d ->
        val y = ((d.y + t * d.speed * 0.05f) % 1f) * (h - mouth.y) + mouth.y
        val depth = (y - mouth.y) / (h - mouth.y)
        val halfWidth = shadeBottomW / 2f + (spread - shadeBottomW / 2f) * depth
        val centre = mouth.x + kotlin.math.sin(swayRad) * (y - mouth.y)
        val x = centre + (d.x * 2f - 1f) * halfWidth * 0.95f + kotlin.math.sin(t * 0.6f + d.phase) * 6 * unit
        val across = 1f - kotlin.math.abs(x - centre) / halfWidth
        if (across <= 0f) return@forEach
        val glint = 0.55f + 0.45f * kotlin.math.sin(t * 1.7f + d.phase * 3f)
        val alpha = (across.coerceAtMost(0.6f) / 0.6f * (1f - depth * 0.5f) * glint).coerceIn(0f, 1f)
        val r = d.radiusDp * unit
        // A soft glow, a faint edge so it shows on a light wall too, and a bright centre.
        drawCircle(warm.copy(alpha = alpha * 0.35f), r * 3f, Offset(x, y))
        drawCircle(Color(0xFF8A6A3A).copy(alpha = alpha * 0.35f), r * 1.25f, Offset(x, y))
        drawCircle(Color(0xFFFFFBF0).copy(alpha = alpha), r, Offset(x, y))
    }

    // The cord, the shade and the glowing bulb under it.
    drawLine(Color(0xFF2B2B2B), pivot, lampTop, 1.6f * unit)
    val shade = androidx.compose.ui.graphics.Path().apply {
        moveTo(lampTop.x - shadeTopW / 2f, lampTop.y)
        lineTo(lampTop.x + shadeTopW / 2f, lampTop.y)
        lineTo(mouth.x + shadeBottomW / 2f, mouth.y)
        lineTo(mouth.x - shadeBottomW / 2f, mouth.y)
        close()
    }
    drawCircle(Brush.radialGradient(listOf(warm.copy(alpha = 0.7f), Color.Transparent), mouth, 22 * unit), 22 * unit, mouth)
    drawPath(shade, Brush.verticalGradient(listOf(Color(0xFF3E4A3D), Color(0xFF26302A)), startY = lampTop.y, endY = mouth.y))
    drawRect(Color(0xFFB08D57), Offset(lampTop.x - shadeTopW / 2f - unit, lampTop.y - 2 * unit), androidx.compose.ui.geometry.Size(shadeTopW + 2 * unit, 3 * unit))
    drawOval(Color(0xFFFFF4D6), Offset(mouth.x - 7 * unit, mouth.y - 4 * unit), androidx.compose.ui.geometry.Size(14 * unit, 8 * unit))
}
