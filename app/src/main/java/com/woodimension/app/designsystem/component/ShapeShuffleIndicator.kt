package com.woodimension.app.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import com.woodimension.app.designsystem.shapes.toPath
import com.woodimension.app.designsystem.theme.LocalReducedMotion
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.random.Random

/** All 35 Material 3 Expressive shapes, normalised to a unit box so any two can morph. */
private val ExpressiveShapes: List<RoundedPolygon> by lazy {
    with(MaterialShapes) {
        listOf(
            Circle, Square, Slanted, Arch, Fan, Arrow, SemiCircle, Oval, Pill, Triangle,
            Diamond, ClamShell, Pentagon, Gem, Sunny, VerySunny, Cookie4Sided, Cookie6Sided,
            Cookie7Sided, Cookie9Sided, Cookie12Sided, Ghostish, Clover4Leaf, Clover8Leaf,
            Burst, SoftBurst, Boom, SoftBoom, Flower, Puffy, PuffyDiamond, PixelCircle,
            PixelTriangle, Bun, Heart,
        ).map { it.normalized() }
    }
}

/** How many shapes the indicator plays through (all of the Material 3 Expressive set). */
internal val ExpressiveShapeCount: Int get() = ExpressiveShapes.size

/**
 * Hands out every shape once in a random order (a "playlist"), then shuffles a fresh
 * playlist. A new playlist never starts with the shape the last one ended on, so no morph is
 * ever a shape turning into itself.
 */
internal class ShapePlaylist(private val size: Int, private val random: Random = Random.Default) {
    private var order: List<Int> = emptyList()
    private var position = 0
    private var last = -1

    fun next(): Int {
        if (position >= order.size) {
            order = (0 until size).shuffled(random).let { shuffled ->
                if (size > 1 && shuffled.first() == last) shuffled.drop(1) + shuffled.first() else shuffled
            }
            position = 0
        }
        return order[position++].also { last = it }
    }
}

/** Time for one shape to morph into the next. */
private const val MorphMillis = 650

/** Springy settle, like the Material 3 Expressive loading indicator: quick start, slight overshoot. */
private val MorphEasing = androidx.compose.animation.core.CubicBezierEasing(0.34f, 1.3f, 0.64f, 1f)

/** Extra quarter turn each shape adds as it morphs, on top of the slow steady spin. */
private const val TurnPerMorph = 90f

/**
 * A Material 3 Expressive loading indicator, in the style of Google Pay and the Play Store:
 * a shape that keeps morphing into another, inside a round highlight in the theme's colours.
 *
 * It plays all 35 expressive shapes in a random order, then reshuffles and starts again.
 * Each morph springs in about 0.65 s while the shape turns. When [active] is false (or with
 * Reduce motion) it rests on a single shape, so it can stand in for an icon when idle.
 *
 * As a loading indicator it keeps running in Performance mode and while the app is idle
 * (only decorative loops pause then), but it only runs while [active].
 */
@Composable
fun ShapeShuffleIndicator(
    active: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    shapeColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    random: Random = Random.Default,
) {
    val reduced = LocalReducedMotion.current
    val playlist = remember { ShapePlaylist(ExpressiveShapes.size, random) }
    // The shape a morph ends on (and the next one starts from).
    val showing = remember { intArrayOf(playlist.next()) }
    // The morph being played. Starts as a still shape (a shape "morphing" into itself).
    var morph by remember { mutableStateOf(ExpressiveShapes[showing[0]].let { Morph(it, it) }) }
    val progress = remember { Animatable(1f) }
    val rotation = remember { Animatable(0f) }
    val path = remember { Path() }

    LaunchedEffect(active, reduced) {
        if (!active || reduced) {
            // Stopped: let the current morph finish, so it rests on a whole shape.
            progress.animateTo(1f, tween(if (reduced) 0 else 200))
            return@LaunchedEffect
        }
        coroutineScope {
            // A slow, steady turn underneath the morphs.
            launch {
                while (true) rotation.animateTo(rotation.value + 360f, tween(6_000, easing = LinearEasing))
            }
            while (true) {
                val next = playlist.next()
                morph = Morph(ExpressiveShapes[showing[0]], ExpressiveShapes[next])
                showing[0] = next
                progress.snapTo(0f)
                launch { rotation.animateTo(rotation.value + TurnPerMorph, spring(dampingRatio = 0.7f, stiffness = 200f)) }
                progress.animateTo(1f, tween(MorphMillis, easing = MorphEasing))
            }
        }
    }

    Box(
        modifier
            .size(size)
            .background(containerColor, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        // The shape fills about 70% of the circle, so its points never reach the edge.
        Canvas(Modifier.size(size * 0.7f)) {
            val p = progress.value
            rotate(rotation.value) {
                drawPath(morph.toPath(p, Rect(0f, 0f, this.size.width, this.size.height), path), shapeColor)
            }
        }
    }
}
