package com.woodimension.studio.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

// Simulated wood grain, the same drawing the customer app uses for its cards and product art
// (app/.../designsystem/component/WoodArt.kt), so Studio's banners look like Woodimension's.

private class GrainStroke(val path: Path, val alpha: Float, val width: Float)
private class GrainKnot(val center: Offset, val radius: Float)
private class WoodGrain(val strokes: List<GrainStroke>, val knots: List<GrainKnot>, val bounds: Rect)

private fun buildWoodGrain(bounds: Rect, seed: Int, lineCount: Int = 26): WoodGrain {
    val random = Random(seed)
    val step = max(4f, bounds.width / 48f)
    val twoPi = (2 * PI).toFloat()
    val strokes = List(lineCount) { i ->
        val baseY = bounds.top + bounds.height * (i + random.nextFloat() * 0.8f) / lineCount
        val amplitude = bounds.height * (0.004f + random.nextFloat() * 0.018f)
        val frequency = (1.2f + random.nextFloat() * 2.4f) * twoPi / max(1f, bounds.width)
        val phase = random.nextFloat() * twoPi
        val path = Path()
        var x = bounds.left - step
        var first = true
        while (x <= bounds.right + step) {
            val t = x - bounds.left
            val y = baseY + sin(t * frequency + phase) * amplitude + sin(t * frequency * 2.7f + phase * 1.3f) * amplitude * 0.35f
            if (first) path.moveTo(x, y) else path.lineTo(x, y)
            first = false
            x += step
        }
        GrainStroke(path, alpha = 0.08f + random.nextFloat() * 0.22f, width = 0.6f + random.nextFloat() * 2f)
    }
    val knots = if (random.nextFloat() > 0.35f) {
        listOf(
            GrainKnot(
                Offset(bounds.left + bounds.width * (0.2f + random.nextFloat() * 0.6f), bounds.top + bounds.height * (0.2f + random.nextFloat() * 0.6f)),
                min(bounds.width, bounds.height) * (0.03f + random.nextFloat() * 0.03f),
            ),
        )
    } else emptyList()
    return WoodGrain(strokes, knots, bounds)
}

private fun DrawScope.drawWoodGrain(grain: WoodGrain, base: Color, grainColor: Color) {
    val b = grain.bounds
    drawRect(
        brush = Brush.verticalGradient(listOf(lerp(base, Color.White, 0.08f), base, lerp(base, Color.Black, 0.05f)), startY = b.top, endY = b.bottom),
        topLeft = b.topLeft, size = b.size,
    )
    grain.strokes.forEach { s -> drawPath(s.path, grainColor.copy(alpha = s.alpha), style = Stroke(width = s.width, cap = StrokeCap.Round)) }
    grain.knots.forEach { k ->
        repeat(4) { ring ->
            val grow = 1f + ring * 0.75f
            drawOval(
                color = grainColor.copy(alpha = 0.32f - ring * 0.06f),
                topLeft = Offset(k.center.x - k.radius * grow * 1.8f, k.center.y - k.radius * grow),
                size = Size(k.radius * grow * 3.6f, k.radius * grow * 2f),
                style = Stroke(width = 1.4f),
            )
        }
    }
}

/** Fills the element with simulated wood grain, drawn once into a cached layer. */
fun Modifier.woodGrain(base: Color, grainColor: Color, seed: Int): Modifier =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithCache {
        val grain = buildWoodGrain(Rect(Offset.Zero, size), seed)
        onDrawBehind { drawWoodGrain(grain, base, grainColor) }
    }
