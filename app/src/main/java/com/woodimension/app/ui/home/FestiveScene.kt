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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.woodimension.app.designsystem.theme.LocalReducedMotion
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

private val BulbColours = listOf(Color(0xFFFF3B3B), Color(0xFFFFD43B), Color(0xFF3BD16F), Color(0xFF3B8BFF))

/** How the sky and the cottage look at one time of day. */
class SkyState(
    val top: Color,
    val bottom: Color,
    /** 0 (none) to 1 (all the stars). */
    val stars: Float,
    /** The cottage's windows, 0 (off) to 1 (lit). */
    val windows: Float,
    /** The chimney's smoke, 0 (none) to 1. */
    val smoke: Float,
    /** How brightly the snow is lit, 0 (night) to 1 (day). */
    val light: Float,
    /** The sun's centre as a fraction of the banner's height, or null when it isn't in the picture. */
    val sunY: Float?,
) {
    /** Dark words on a bright sky, white words on a dark one. */
    val darkText: Boolean get() = lerp(top, bottom, 0.45f).luminance() > 0.33f
    val text: Color get() = if (darkText) Color(0xFF10233F) else Color.White
    val eyebrow: Color get() = if (darkText) Color(0xFFB71C1C) else Color(0xFFFFD966)
}

private class Key(val hour: Float, val top: Color, val bottom: Color, val stars: Float, val windows: Float, val smoke: Float, val light: Float)

/**
 * The sky through the day: night until dawn, the sunrise at about 7, a bright day sky (no sun) from about 9, the sunset
 * at about 4 to 5, and the darkest night from 6 in the evening. Between these it blends smoothly.
 */
private val Keys = listOf(
    Key(0f, Color(0xFF0A1832), Color(0xFF1F3B68), 1f, 1f, 1f, 0.15f),
    Key(5.6f, Color(0xFF0A1832), Color(0xFF1F3B68), 1f, 1f, 1f, 0.15f),
    Key(6.5f, Color(0xFF263769), Color(0xFFB9707A), 0.35f, 0.8f, 1f, 0.35f),
    Key(7.2f, Color(0xFF4F6FAA), Color(0xFFF7B267), 0f, 0.4f, 0.6f, 0.65f),
    Key(8.3f, Color(0xFF5F98D6), Color(0xFFD9ECF8), 0f, 0f, 0.2f, 0.9f),
    Key(9.5f, Color(0xFF3F87D6), Color(0xFFBFE2F7), 0f, 0f, 0f, 1f),
    Key(15.2f, Color(0xFF3F87D6), Color(0xFFBFE2F7), 0f, 0f, 0f, 1f),
    Key(16.2f, Color(0xFF5068A8), Color(0xFFF4A261), 0f, 0.3f, 0.5f, 0.7f),
    Key(17.0f, Color(0xFF2E2F66), Color(0xFFD9675B), 0.2f, 0.8f, 1f, 0.45f),
    Key(17.6f, Color(0xFF16204A), Color(0xFF5A3E6E), 0.6f, 1f, 1f, 0.25f),
    Key(18.0f, Color(0xFF0A1832), Color(0xFF1F3B68), 1f, 1f, 1f, 0.15f),
    Key(24f, Color(0xFF0A1832), Color(0xFF1F3B68), 1f, 1f, 1f, 0.15f),
)

fun skyAt(hourOfDay: Float): SkyState {
    val h = ((hourOfDay % 24f) + 24f) % 24f
    val i = Keys.indexOfLast { it.hour <= h }.coerceIn(0, Keys.size - 2)
    val a = Keys[i]
    val b = Keys[i + 1]
    val f = ((h - a.hour) / (b.hour - a.hour)).coerceIn(0f, 1f)
    fun mix(x: Float, y: Float) = x + (y - x) * f
    // The sun comes up from behind the hill between 6:30 and 8:30, and goes down behind it between 15:30 and 17:30.
    val sunY = when {
        h in 6.5f..8.5f -> 0.84f - 0.9f * (h - 6.5f) / 2f
        h in 15.5f..17.5f -> -0.06f + 0.9f * (h - 15.5f) / 2f
        else -> null
    }
    return SkyState(lerp(a.top, b.top, f), lerp(a.bottom, b.bottom, f), mix(a.stars, b.stars), mix(a.windows, b.windows), mix(a.smoke, b.smoke), mix(a.light, b.light), sunY)
}

/**
 * Christmas behind the banner's words, at [hour] of the day: the sky (sunrise, day, sunset or night, with stars), a
 * string of red, yellow, green and blue lights on a black cable switching between a few patterns, falling snow, a
 * snowy hill with tyre tracks up to a cottage (lit windows and a smoking chimney in the evening and at night), and a
 * snowman with twig arms, three buttons and a carrot nose. Everything sits to the right and along the bottom, so the
 * words on the left stay easy to read. With Reduce motion it's a still picture.
 */
@Composable
fun FestiveScene(hour: Float, modifier: Modifier = Modifier) {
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
    val sky = remember(hour) { skyAt(hour) }
    // Time is read only while drawing: the scene redraws each frame without recomposing anything.
    Canvas(modifier) {
        val t = time
        drawRect(Brush.verticalGradient(listOf(sky.top, sky.bottom)))
        if (sky.stars > 0.02f) drawStars(sky.stars, t)
        sky.sunY?.let { drawSun(it) }
        drawBackHill(sky)
        drawTrack(sky)
        drawCottage(sky, t)
        drawFrontHill(sky)
        drawSnowman(sky)
        drawSnow(flakes, t)
        drawLights(t, sky)
    }
}

private class Flake(val x: Float, val y: Float, val radiusDp: Float, val speed: Float, val phase: Float)

private fun DrawScope.drawStars(amount: Float, t: Float) {
    val r = Random(3)
    repeat(22) { k ->
        val x = size.width * (0.40f + r.nextFloat() * 0.60f)
        val y = size.height * (0.12f + r.nextFloat() * 0.38f)
        val twinkle = 0.75f + 0.25f * sin(t * (1.5f + k % 3) + k)
        drawCircle(Color.White.copy(alpha = (0.35f + r.nextFloat() * 0.5f) * amount * twinkle), radius = (0.7f + r.nextFloat() * 0.6f) * 1.dp.toPx(), center = Offset(x, y))
    }
}

private fun DrawScope.drawSun(centreY: Float) {
    val c = Offset(size.width * 0.60f, size.height * centreY)
    val r = 15.dp.toPx()
    drawCircle(Brush.radialGradient(listOf(Color(0x88FFD27A), Color.Transparent), c, r * 4f), r * 4f, c)
    drawCircle(Color(0xFFFFE08A), r, c)
    drawCircle(Color(0xFFFFF3C4), r * 0.7f, c)
}

/** The far hill: a broad, rounded rise with its top under the cottage. */
private fun DrawScope.backHillY(x: Float): Float {
    val f = x / size.width
    val d = (f - 0.78f) / 0.27f
    return size.height * (0.90f - 0.33f * exp(-d * d))
}

/** The near hill in the bottom right corner, where the snowman stands. */
private fun DrawScope.frontHillY(x: Float): Float {
    val f = x / size.width
    val d = (f - 0.93f) / 0.22f
    return size.height * (1.0f - 0.15f * exp(-d * d))
}

private fun snowColours(sky: SkyState): Pair<Color, Color> {
    // Bluish at night, bright white by day, warm at sunrise and sunset (from the sky's lower colour).
    val night = Color(0xFFB4C4DC) to Color(0xFF8FA4C2)
    val day = Color(0xFFFFFFFF) to Color(0xFFE2EBF6)
    val lit = lerp(night.first, day.first, sky.light) to lerp(night.second, day.second, sky.light)
    return lerp(lit.first, sky.bottom, 0.12f) to lerp(lit.second, sky.bottom, 0.12f)
}

private fun DrawScope.hillPath(y: DrawScope.(Float) -> Float, fromX: Float = 0f, toX: Float = size.width): Path = Path().apply {
    moveTo(fromX, y(fromX))
    var x = fromX
    val step = size.width / 60f
    while (x < toX) { x = (x + step).coerceAtMost(toX); lineTo(x, y(x)) }
    lineTo(toX, size.height); lineTo(fromX, size.height); close()
}

private fun DrawScope.drawBackHill(sky: SkyState) {
    val (light, shade) = snowColours(sky)
    drawPath(hillPath({ backHillY(it) }), Brush.verticalGradient(listOf(light, shade), startY = size.height * 0.55f, endY = size.height))
}

/**
 * Tyre tracks on the hill, from the bottom of the banner up to the cottage door. Every point is on the hill's snow
 * (never above its edge), and the two tracks narrow as they go further away.
 */
private fun DrawScope.drawTrack(sky: SkyState) {
    val w = size.width
    val doorX = w * 0.78f
    val startX = w * 0.30f
    fun point(u: Float): Offset {
        val x = startX + (doorX - startX) * u - w * 0.07f * sin(u * PI.toFloat())
        val surface = backHillY(x)
        // Near the bottom of the banner at the start, reaching the hill's top edge at the door.
        val depth = (1f - u).let { it * it } * (size.height - surface) * 0.92f
        return Offset(x, surface + depth + 1.dp.toPx() * (1f - u))
    }
    val track = lerp(snowColours(sky).second, Color(0xFF5E6F88), 0.45f)
    val steps = 36
    for (i in 0 until steps - 1) {
        if (i % 2 == 1) continue // marks, not lines
        val u0 = i / steps.toFloat()
        val u1 = (i + 1) / steps.toFloat()
        val p0 = point(u0)
        val p1 = point(u1)
        val gap = (1f - u0 * 0.88f) * 8.dp.toPx()
        val width = (1f - u0 * 0.75f) * 2.2.dp.toPx()
        // The two tracks sit side by side across the slope (left and right of the path, seen from above).
        drawLine(track, Offset(p0.x - gap, p0.y), Offset(p1.x - gap * (1f - 0.88f / steps), p1.y), width, StrokeCap.Round)
        drawLine(track, Offset(p0.x + gap, p0.y), Offset(p1.x + gap * (1f - 0.88f / steps), p1.y), width, StrokeCap.Round)
    }
}

private fun DrawScope.drawCottage(sky: SkyState, t: Float) {
    val unit = 1.dp.toPx()
    val cx = size.width * 0.78f
    val bodyW = 46 * unit
    val bodyH = 28 * unit
    val left = cx - bodyW / 2
    // The walls go down to the lowest point of the snow under them, so no corner floats; the snow is then drawn
    // in front of the bottom of the walls, so the cottage sits in it.
    val base = maxOf(backHillY(left), backHillY(left + bodyW)) + 3 * unit
    val top = base - bodyH

    // Chimney (behind the roof) and its smoke.
    val chimneyX = cx + bodyW * 0.22f
    val chimneyTop = top - 22 * unit
    drawRect(Color(0xFF7A3E2B), Offset(chimneyX, chimneyTop), Size(7 * unit, 16 * unit))
    drawRect(Color.White, Offset(chimneyX - unit, chimneyTop - 2 * unit), Size(9 * unit, 3 * unit))
    if (sky.smoke > 0.02f) {
        repeat(5) { k ->
            val p = ((t * 0.28f + k / 5f) % 1f)
            val x = chimneyX + 3.5f * unit + sin(p * 7f + k) * 3 * unit + p * 12 * unit
            val y = chimneyTop - 4 * unit - p * 38 * unit
            drawCircle(Color(0xFFCFD8E3).copy(alpha = 0.6f * (1f - p) * sky.smoke), radius = (3f + p * 7f) * unit, center = Offset(x, y))
        }
    }

    // Walls, roof with snow, door and two windows.
    val dim = 1f - 0.35f * (1f - sky.light)
    fun shaded(c: Color) = Color(c.red * dim, c.green * dim, c.blue * dim, c.alpha)
    drawRect(shaded(Color(0xFF9C5A3C)), Offset(left, top), Size(bodyW, bodyH))
    val roof = Path().apply {
        moveTo(left - 6 * unit, top + 2 * unit)
        lineTo(cx, top - 20 * unit)
        lineTo(left + bodyW + 6 * unit, top + 2 * unit)
        close()
    }
    drawPath(roof, shaded(Color(0xFF5B2E22)))
    val snowRoof = Path().apply {
        moveTo(left - 7 * unit, top + 2 * unit)
        lineTo(cx, top - 22 * unit)
        lineTo(left + bodyW + 7 * unit, top + 2 * unit)
        lineTo(left + bodyW + 3 * unit, top - 1 * unit)
        lineTo(cx, top - 16 * unit)
        lineTo(left - 3 * unit, top - 1 * unit)
        close()
    }
    drawPath(snowRoof, snowColours(sky).first)
    val doorW = 9 * unit
    drawRect(shaded(Color(0xFF4A2418)), Offset(cx - doorW / 2, base - 19 * unit), Size(doorW, 16 * unit))
    listOf(left + 5 * unit, left + bodyW - 15 * unit).forEachIndexed { k, wx ->
        val flicker = (0.88f + 0.08f * sin(t * 6f + k * 2.1f) + 0.04f * sin(t * 13f + k)) * sky.windows
        val glass = lerp(Color(0xFF6E8BAE), Color(0xFFFFD36B), flicker.coerceIn(0f, 1f))
        if (flicker > 0.05f) {
            val glowCentre = Offset(wx + 5 * unit, top + 12 * unit)
            drawCircle(
                Brush.radialGradient(listOf(Color(0xFFFFC24A).copy(alpha = 0.45f * flicker), Color.Transparent), glowCentre, 16 * unit),
                radius = 16 * unit, center = glowCentre,
            )
        }
        drawRect(glass, Offset(wx, top + 7 * unit), Size(10 * unit, 10 * unit))
        drawLine(Color(0xFF7A3E2B), Offset(wx + 5 * unit, top + 7 * unit), Offset(wx + 5 * unit, top + 17 * unit), unit)
        drawLine(Color(0xFF7A3E2B), Offset(wx, top + 12 * unit), Offset(wx + 10 * unit, top + 12 * unit), unit)
    }

    // Snow banked against the bottom of the walls, following the hill.
    val (light, shade) = snowColours(sky)
    val drift = Path().apply {
        val from = left - 8 * unit
        val to = left + bodyW + 8 * unit
        moveTo(from, backHillY(from))
        var x = from
        while (x < to) {
            x = (x + 2 * unit).coerceAtMost(to)
            // A little heap against the walls, sloping into the hill at both ends.
            val e = ((x - from) / (to - from)).let { sin(it * PI.toFloat()) }
            lineTo(x, minOf(backHillY(x), base - 3 * unit * e))
        }
        lineTo(to, base + 12 * unit); lineTo(from, base + 12 * unit); close()
    }
    drawPath(drift, Brush.verticalGradient(listOf(light, shade), startY = size.height * 0.55f, endY = size.height))
}

private fun DrawScope.drawFrontHill(sky: SkyState) {
    val (light, shade) = snowColours(sky)
    drawPath(hillPath({ frontHillY(it) }, fromX = size.width * 0.55f), Brush.verticalGradient(listOf(lerp(light, Color.White, 0.3f), light), startY = size.height * 0.8f, endY = size.height))
}

private fun DrawScope.drawSnowman(sky: SkyState) {
    val unit = 1.dp.toPx()
    val cx = size.width * 0.91f
    val ground = frontHillY(cx) + 4 * unit
    val (light, shade) = snowColours(sky)
    val snow = lerp(light, Color.White, 0.5f)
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
 * A string of lights along the top on a black cable, draped in three loops. The bulbs go red, yellow, green, blue in
 * turn and switch between four patterns every few seconds: a chase, one colour at a time, a twinkle, and every
 * other bulb.
 */
private fun DrawScope.drawLights(t: Float, sky: SkyState) {
    val w = size.width
    val unit = 1.dp.toPx()
    val loops = 3
    val sag = 12 * unit
    val top = 4 * unit
    fun wireY(x: Float): Float {
        val f = (x / w * loops) % 1f
        return top + sag * sin(f * PI.toFloat())
    }
    val wire = Path().apply {
        moveTo(0f, wireY(0f))
        var x = 0f
        while (x < w) { x = (x + w / 120f).coerceAtMost(w); lineTo(x, wireY(x)) }
    }
    // The black cable, with a faint sheen along its top so it shows on a night sky too.
    drawPath(wire, Color(0xFF0B0B0B), style = Stroke(2.2f * unit, cap = StrokeCap.Round))
    drawPath(wire, Color.White.copy(alpha = if (sky.darkText) 0.18f else 0.32f), style = Stroke(0.7f * unit, cap = StrokeCap.Round))

    val count = (w / (22 * unit)).toInt().coerceAtLeast(8)
    val pattern = ((t / 6f).toInt()) % 4
    for (i in 0 until count) {
        val x = (i + 0.5f) * w / count
        val socketTop = wireY(x)
        val y = socketTop + 6.5f * unit
        val colourIndex = i % BulbColours.size
        val brightness = when (pattern) {
            0 -> if ((i + (t * 5f).toInt()) % 4 == 0) 1f else 0.25f // chase
            1 -> if (colourIndex == (t * 1.4f).toInt() % 4) 1f else 0.25f // one colour at a time
            2 -> 0.55f + 0.45f * sin(t * 3.2f + i * 1.7f + colourIndex) // twinkle
            else -> if (i % 2 == (t * 2f).toInt() % 2) 1f else 0.25f // every other bulb
        }.coerceIn(0.2f, 1f)
        val colour = BulbColours[colourIndex]
        // Each bulb hangs from the cable on a black socket.
        drawRect(Color(0xFF0B0B0B), Offset(x - 1.8f * unit, socketTop - 0.5f * unit), Size(3.6f * unit, 3.6f * unit))
        if (brightness > 0.5f) {
            drawCircle(
                Brush.radialGradient(listOf(colour.copy(alpha = 0.55f * brightness), Color.Transparent), Offset(x, y), 11 * unit),
                radius = 11 * unit, center = Offset(x, y),
            )
        }
        drawOval(colour.copy(alpha = 0.35f + 0.65f * brightness), topLeft = Offset(x - 3 * unit, y - 3.5f * unit), size = Size(6 * unit, 8 * unit))
        drawCircle(Color.White.copy(alpha = 0.55f * brightness), 1.1f * unit, Offset(x - 1 * unit, y - 1.2f * unit))
    }
}
