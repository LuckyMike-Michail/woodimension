package com.woodimension.app.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.woodimension.app.designsystem.theme.LocalReducedMotion
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

/** The festive banner's night sky, and the colours its text uses on it. */
object FestiveColors {
    val SkyTop = Color(0xFF0E2347)
    val SkyBottom = Color(0xFF2E4F82)
    val Text = Color.White
    val Eyebrow = Color(0xFFFFD966)
}

private val BulbColours = listOf(Color(0xFFFF3B3B), Color(0xFFFFD43B), Color(0xFF3BD16F), Color(0xFF3B8BFF))

/**
 * Christmas behind the banner's words: a night sky with falling snow, a string of red, yellow, green and blue lights
 * that switch between a few patterns, a snowy hill with tyre tracks leading up to a cottage with lit windows and a
 * smoking chimney, and a snowman with twig arms, three buttons and a carrot nose. Everything sits to the right and
 * along the bottom, so the words on the left stay easy to read. With Reduce motion it's a still picture.
 */
@Composable
fun FestiveScene(modifier: Modifier = Modifier) {
    val reduced = LocalReducedMotion.current
    var time by remember { mutableFloatStateOf(2.6f) }
    if (!reduced) {
        LaunchedEffect(Unit) {
            val start = withFrameNanos { it }
            while (true) withFrameNanos { time = (it - start) / 1_000_000_000f }
        }
    }
    val flakes = remember {
        val r = Random(7)
        List(46) { Flake(r.nextFloat(), r.nextFloat(), 0.6f + r.nextFloat() * 1.6f, 0.25f + r.nextFloat() * 0.5f, r.nextFloat() * 6.28f) }
    }
    // Read only while drawing: the scene redraws each frame without recomposing anything.
    Canvas(modifier) {
        val t = time
        drawRect(Brush.verticalGradient(listOf(FestiveColors.SkyTop, FestiveColors.SkyBottom)))
        drawStars()
        drawHillsAndTrack()
        drawCottage(t)
        drawSnowman()
        drawSnow(flakes, t)
        drawLights(t)
    }
}

private class Flake(val x: Float, val y: Float, val radiusDp: Float, val speed: Float, val phase: Float)

private fun DrawScope.drawStars() {
    val r = Random(3)
    repeat(14) {
        val x = size.width * (0.45f + r.nextFloat() * 0.55f)
        val y = size.height * (0.12f + r.nextFloat() * 0.3f)
        drawCircle(Color.White.copy(alpha = 0.35f + r.nextFloat() * 0.4f), radius = 0.8.dp.toPx(), center = Offset(x, y))
    }
}

/** The far hill's height at [x] (the cottage stands on it). */
private fun DrawScope.backHillY(x: Float): Float {
    val f = x / size.width
    // Low on the left, under the words and the button; it rises on the right, under the cottage.
    val s = ((f - 0.35f) / 0.6f).coerceIn(0f, 1f)
    return size.height * (0.89f - 0.34f * s * s * (3f - 2f * s))
}

private fun DrawScope.drawHillsAndTrack() {
    val w = size.width
    val h = size.height
    val back = Path().apply {
        moveTo(0f, backHillY(0f))
        var x = 0f
        while (x <= w) { lineTo(x, backHillY(x)); x += w / 40f }
        lineTo(w, h); lineTo(0f, h); close()
    }
    drawPath(back, Brush.verticalGradient(listOf(Color(0xFFE6EEF8), Color(0xFFC9D8EC)), startY = h * 0.5f, endY = h))

    // Tyre tracks from the bottom of the banner up to the cottage door, narrowing with distance.
    val door = Offset(w * 0.74f, backHillY(w * 0.74f))
    val start = Offset(w * 0.30f, h * 1.02f)
    val c1 = Offset(w * 0.62f, h * 0.98f)
    val c2 = Offset(w * 0.52f, h * 0.70f)
    fun bez(u: Float): Offset {
        val a = 1 - u
        return Offset(
            a * a * a * start.x + 3 * a * a * u * c1.x + 3 * a * u * u * c2.x + u * u * u * door.x,
            a * a * a * start.y + 3 * a * a * u * c1.y + 3 * a * u * u * c2.y + u * u * u * door.y,
        )
    }
    val steps = 34
    for (i in 0 until steps) {
        if (i % 2 == 1) continue // marks, not lines
        val u0 = i / steps.toFloat()
        val u1 = (i + 1) / steps.toFloat()
        val p0 = bez(u0)
        val p1 = bez(u1)
        val gap = (1f - u0 * 0.85f) * 9.dp.toPx()
        val dx = p1.x - p0.x
        val dy = p1.y - p0.y
        val len = kotlin.math.sqrt(dx * dx + dy * dy).coerceAtLeast(0.01f)
        val nx = -dy / len * gap
        val ny = dx / len * gap
        val width = (1f - u0 * 0.7f) * 2.2.dp.toPx()
        val track = Color(0xFF9FB2CC)
        drawLine(track, Offset(p0.x + nx, p0.y + ny), Offset(p1.x + nx, p1.y + ny), width, StrokeCap.Round)
        drawLine(track, Offset(p0.x - nx, p0.y - ny), Offset(p1.x - nx, p1.y - ny), width, StrokeCap.Round)
    }

    // The near hill, where the snowman stands.
    val front = Path().apply {
        moveTo(w * 0.55f, h)
        quadraticTo(w * 0.80f, h * 0.80f, w, h * 0.84f)
        lineTo(w, h); close()
    }
    drawPath(front, Color(0xFFF5F9FE))
}

private fun DrawScope.drawCottage(t: Float) {
    val unit = 1.dp.toPx()
    val cx = size.width * 0.74f
    val base = backHillY(cx) + 2 * unit
    val bodyW = 46 * unit
    val bodyH = 28 * unit
    val left = cx - bodyW / 2
    val top = base - bodyH

    // Chimney (behind the roof) and its smoke.
    val chimneyX = cx + bodyW * 0.22f
    val chimneyTop = top - 22 * unit
    drawRect(Color(0xFF7A3E2B), Offset(chimneyX, chimneyTop), Size(7 * unit, 16 * unit))
    drawRect(Color.White, Offset(chimneyX - unit, chimneyTop - 2 * unit), Size(9 * unit, 3 * unit))
    repeat(5) { k ->
        val p = ((t * 0.28f + k / 5f) % 1f)
        val x = chimneyX + 3.5f * unit + sin(p * 7f + k) * 3 * unit + p * 12 * unit
        val y = chimneyTop - 4 * unit - p * 38 * unit
        drawCircle(Color(0xFFCFD8E3).copy(alpha = 0.6f * (1f - p)), radius = (3f + p * 7f) * unit, center = Offset(x, y))
    }

    // Walls, roof with snow, door and two warm windows.
    drawRect(Color(0xFF9C5A3C), Offset(left, top), Size(bodyW, bodyH))
    val roof = Path().apply {
        moveTo(left - 6 * unit, top + 2 * unit)
        lineTo(cx, top - 20 * unit)
        lineTo(left + bodyW + 6 * unit, top + 2 * unit)
        close()
    }
    drawPath(roof, Color(0xFF5B2E22))
    val snowRoof = Path().apply {
        moveTo(left - 7 * unit, top + 2 * unit)
        lineTo(cx, top - 22 * unit)
        lineTo(left + bodyW + 7 * unit, top + 2 * unit)
        lineTo(left + bodyW + 3 * unit, top - 1 * unit)
        lineTo(cx, top - 16 * unit)
        lineTo(left - 3 * unit, top - 1 * unit)
        close()
    }
    drawPath(snowRoof, Color.White)
    val doorW = 9 * unit
    drawRect(Color(0xFF4A2418), Offset(cx - doorW / 2, base - 16 * unit), Size(doorW, 16 * unit))
    drawCircle(Color(0xFFFFD36B), radius = 0.9f * unit, center = Offset(cx + doorW / 2 - 2 * unit, base - 8 * unit))
    listOf(left + 5 * unit, left + bodyW - 15 * unit).forEachIndexed { k, wx ->
        val flicker = 0.85f + 0.12f * sin(t * 6f + k * 2.1f) + 0.05f * sin(t * 13f + k)
        val glowCentre = Offset(wx + 5 * unit, top + 12 * unit)
        drawCircle(
            Brush.radialGradient(listOf(Color(0xFFFFC24A).copy(alpha = 0.45f * flicker), Color.Transparent), glowCentre, 16 * unit),
            radius = 16 * unit, center = glowCentre,
        )
        drawRect(Color(0xFFFFD36B).copy(alpha = flicker), Offset(wx, top + 7 * unit), Size(10 * unit, 10 * unit))
        drawLine(Color(0xFF7A3E2B), Offset(wx + 5 * unit, top + 7 * unit), Offset(wx + 5 * unit, top + 17 * unit), unit)
        drawLine(Color(0xFF7A3E2B), Offset(wx, top + 12 * unit), Offset(wx + 10 * unit, top + 12 * unit), unit)
    }
}

private fun DrawScope.drawSnowman() {
    val unit = 1.dp.toPx()
    val cx = size.width * 0.90f
    val ground = size.height * 0.93f
    val snow = Color(0xFFFDFEFF)
    val shade = Color(0xFFD5E1F0)
    val bottomR = 15 * unit
    val middleR = 11 * unit
    val headR = 8 * unit
    val bottomC = Offset(cx, ground - bottomR)
    val middleC = Offset(cx, bottomC.y - bottomR - middleR + 4 * unit)
    val headC = Offset(cx, middleC.y - middleR - headR + 3 * unit)

    // Twig arms, each with a little side twig, behind the body.
    val twig = Color(0xFF6B4226)
    val leftHand = Offset(cx - middleR - 14 * unit, middleC.y - 9 * unit)
    drawLine(twig, Offset(cx - middleR + 2 * unit, middleC.y), leftHand, 1.8f * unit, StrokeCap.Round)
    drawLine(twig, Offset(cx - middleR - 8 * unit, middleC.y - 5 * unit), Offset(cx - middleR - 11 * unit, middleC.y - 1 * unit), 1.4f * unit, StrokeCap.Round)
    drawLine(twig, leftHand, Offset(leftHand.x - 3 * unit, leftHand.y - 3 * unit), 1.2f * unit, StrokeCap.Round)
    val rightHand = Offset(cx + middleR + 13 * unit, middleC.y - 11 * unit)
    drawLine(twig, Offset(cx + middleR - 2 * unit, middleC.y), rightHand, 1.8f * unit, StrokeCap.Round)
    drawLine(twig, Offset(cx + middleR + 7 * unit, middleC.y - 6 * unit), Offset(cx + middleR + 9 * unit, middleC.y - 11 * unit), 1.4f * unit, StrokeCap.Round)

    // Three balls of snow, a little shaded on one side.
    listOf(bottomC to bottomR, middleC to middleR, headC to headR).forEach { (c, r) ->
        drawCircle(shade, r, c)
        drawCircle(snow, r * 0.92f, Offset(c.x - r * 0.08f, c.y - r * 0.06f))
    }
    // A red scarf between head and body.
    drawLine(Color(0xFFE53935), Offset(cx - headR * 0.9f, headC.y + headR - 1 * unit), Offset(cx + headR * 0.9f, headC.y + headR - 1 * unit), 3 * unit, StrokeCap.Round)
    drawLine(Color(0xFFE53935), Offset(cx + headR * 0.5f, headC.y + headR), Offset(cx + headR * 0.8f, headC.y + headR + 7 * unit), 2.6f * unit, StrokeCap.Round)

    // Three buttons down the middle ball.
    repeat(3) { k -> drawCircle(Color(0xFF263238), 1.5f * unit, Offset(cx, middleC.y - 5 * unit + k * 5 * unit)) }
    // Face: two eyes, a smile of coal and a carrot nose.
    drawCircle(Color(0xFF263238), 1.3f * unit, Offset(cx - 3 * unit, headC.y - 2 * unit))
    drawCircle(Color(0xFF263238), 1.3f * unit, Offset(cx + 3 * unit, headC.y - 2 * unit))
    repeat(5) { k ->
        val a = (k - 2) * 0.32f
        drawCircle(Color(0xFF263238), 0.8f * unit, Offset(cx + sin(a) * 4 * unit, headC.y + 3.4f * unit + abs(a) * -2.2f * unit))
    }
    val nose = Path().apply {
        moveTo(cx, headC.y - 0.6f * unit)
        lineTo(cx + 10 * unit, headC.y + 1.2f * unit)
        lineTo(cx, headC.y + 1.8f * unit)
        close()
    }
    drawPath(nose, Color(0xFFFF8A1F))
}

private fun DrawScope.drawSnow(flakes: List<Flake>, t: Float) {
    val h = size.height + 8.dp.toPx()
    flakes.forEach { f ->
        val y = ((f.y * h + t * f.speed * 40.dp.toPx()) % h) - 4.dp.toPx()
        val x = f.x * size.width + sin(t * 0.9f + f.phase) * 6.dp.toPx()
        drawCircle(Color.White.copy(alpha = 0.85f), f.radiusDp.dp.toPx(), Offset(x, y))
    }
}

/**
 * A string of lights along the top, draped in three loops. The bulbs go red, yellow, green, blue in turn and switch
 * between four patterns every few seconds: a chase, one colour at a time, a twinkle, and every other bulb.
 */
private fun DrawScope.drawLights(t: Float) {
    val w = size.width
    val unit = 1.dp.toPx()
    val loops = 3
    val sag = 12 * unit
    val top = 5 * unit
    fun wireY(x: Float): Float {
        val f = (x / w * loops) % 1f
        return top + sag * sin(f * PI.toFloat())
    }
    val wire = Path().apply {
        moveTo(0f, wireY(0f))
        var x = 0f
        while (x <= w) { lineTo(x, wireY(x)); x += w / 90f }
    }
    drawPath(wire, Color(0xFF1B2A3A), style = Stroke(1.4f * unit))

    val count = (w / (22 * unit)).toInt().coerceAtLeast(8)
    val pattern = ((t / 6f).toInt()) % 4
    for (i in 0 until count) {
        val x = (i + 0.5f) * w / count
        val y = wireY(x) + 5 * unit
        val colourIndex = i % BulbColours.size
        val brightness = when (pattern) {
            0 -> if ((i + (t * 5f).toInt()) % 4 == 0) 1f else 0.25f // chase
            1 -> if (colourIndex == (t * 1.4f).toInt() % 4) 1f else 0.25f // one colour at a time
            2 -> 0.55f + 0.45f * sin(t * 3.2f + i * 1.7f + colourIndex) // twinkle
            else -> if (i % 2 == (t * 2f).toInt() % 2) 1f else 0.25f // every other bulb
        }.coerceIn(0.2f, 1f)
        val colour = BulbColours[colourIndex]
        // Cap, glow and bulb.
        drawRect(Color(0xFF2B3A4A), Offset(x - 1.6f * unit, y - 5.5f * unit), Size(3.2f * unit, 2.6f * unit))
        if (brightness > 0.5f) {
            drawCircle(
                Brush.radialGradient(listOf(colour.copy(alpha = 0.55f * brightness), Color.Transparent), Offset(x, y), 11 * unit),
                radius = 11 * unit, center = Offset(x, y),
            )
        }
        drawOval(
            colour.copy(alpha = 0.35f + 0.65f * brightness),
            topLeft = Offset(x - 3 * unit, y - 3.5f * unit),
            size = Size(6 * unit, 8 * unit),
        )
        drawCircle(Color.White.copy(alpha = 0.55f * brightness), 1.1f * unit, Offset(x - 1 * unit, y - 1.2f * unit))
    }
}
