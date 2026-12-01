@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.woodimension.studio.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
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
import com.woodimension.studio.ui.theme.LocalReducedMotion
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

/**
 * Quick start, gentle landing, and no overshoot: going past the end would stretch the shape
 * beyond its real outline, so each morph lands exactly on the next shape.
 */
private val MorphEasing = FastOutSlowInEasing

/** Time to settle back upright, on a whole shape, when checking stops. */
private const val SettleMillis = 400

/** Extra quarter turn each shape adds as it morphs, on top of the slow steady spin. */
private const val TurnPerMorph = 90f

/**
 * A Material 3 Expressive loading indicator, in the style of Google Pay and the Play Store:
 * a shape that keeps morphing into another, inside a round highlight in the theme's colours.
 *
 * It plays all 35 expressive shapes in a random order, then reshuffles and starts again.
 * Each morph takes about 0.65 s and lands exactly on the next shape (no overshoot) while the
 * shape turns. When [active] goes false it finishes the morph and turns back upright, so it
 * rests on one shape in its original form and can stand in for an icon. With Reduce motion
 * it's a still, upright shape.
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
    // Two separate turns, added together when drawing: a slow steady spin, and a quarter turn
    // per morph. (Driving one value from both made each quarter turn cancel the spin.)
    val spin = remember { Animatable(0f) }
    val turn = remember { Animatable(0f) }
    val path = remember { Path() }

    LaunchedEffect(active, reduced) {
        if (reduced) {
            // Reduce motion: a still, upright shape.
            progress.snapTo(1f)
            spin.snapTo(0f)
            turn.snapTo(0f)
            return@LaunchedEffect
        }
        if (!active) {
            // Stopped: finish the current morph and turn on to the next upright position, so
            // the shape rests in its original form, the right way up.
            val total = spin.value + turn.value
            val upright = kotlin.math.ceil(total / 360f) * 360f
            coroutineScope {
                launch { progress.animateTo(1f, tween(SettleMillis, easing = MorphEasing)) }
                turn.animateTo(upright - spin.value, tween(SettleMillis, easing = MorphEasing))
            }
            return@LaunchedEffect
        }
        coroutineScope {
            launch {
                while (true) spin.animateTo(spin.value + 360f, tween(6_000, easing = LinearEasing))
            }
            while (true) {
                val next = playlist.next()
                morph = Morph(ExpressiveShapes[showing[0]], ExpressiveShapes[next])
                showing[0] = next
                progress.snapTo(0f)
                coroutineScope {
                    launch { turn.animateTo(turn.value + TurnPerMorph, tween(MorphMillis, easing = MorphEasing)) }
                    progress.animateTo(1f, tween(MorphMillis, easing = MorphEasing))
                }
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
            // Never past either end, so the outline is always a real shape or a blend of two.
            val p = progress.value.coerceIn(0f, 1f)
            rotate(spin.value + turn.value) {
                drawPath(morph.toPath(p, Rect(0f, 0f, this.size.width, this.size.height), path), shapeColor)
            }
        }
    }
}
