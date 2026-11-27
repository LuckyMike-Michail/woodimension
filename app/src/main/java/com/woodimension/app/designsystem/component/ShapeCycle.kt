package com.woodimension.app.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import com.woodimension.app.designsystem.shapes.toPath
import com.woodimension.app.designsystem.theme.LocalAmbientMotion
import com.woodimension.app.designsystem.theme.LocalReducedMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

/** Each shape's turn, holding plus morphing into the next (a new shape every 2.5 s). */
private const val SHAPE_MILLIS = 2_500

/** How long the morph into the next shape takes, at the end of each turn. */
private const val MORPH_MILLIS = 700

/** Steady clockwise turn underneath everything. */
private const val SPIN_MILLIS = 6_000

/** Extra clockwise twist during each morph, so the shape turns into the next one. */
private const val TWIST_DEGREES = 90f

/** Whether a shape's first (randomly delayed) turn has started. */
private class StartedFlag(var value: Boolean = false)

/** Material's emphasised easing: quick to start, long soft landing (no robotic linear blend). */
private val Emphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)

/**
 * The order the shapes cycle through, ending back at the circle:
 * circle → 4, 6, 7, 9, 12-sided cookies → 8-leaf clover → 4-leaf clover → circle.
 */
private val CycleShapes: List<RoundedPolygon> by lazy {
    listOf(
        MaterialShapes.Circle,
        MaterialShapes.Cookie4Sided,
        MaterialShapes.Cookie6Sided,
        MaterialShapes.Cookie7Sided,
        MaterialShapes.Cookie9Sided,
        MaterialShapes.Cookie12Sided,
        MaterialShapes.Clover8Leaf,
        MaterialShapes.Clover4Leaf,
    ).map { it.normalized() }
}

/**
 * Morphs between any two shapes, built the first time each pair is needed and then reused
 * by every shape on screen (they're immutable). Only touched on the main thread.
 */
private val pairMorphs = HashMap<Int, Morph>()

private fun morphBetween(from: Int, to: Int): Morph =
    pairMorphs.getOrPut(from * 16 + to) { Morph(CycleShapes[from], CycleShapes[to]) }

/**
 * Which shape is showing and which comes next.
 *
 * - Fixed order: circle, cookies, clovers, back to circle (the empty Collection screen).
 * - Random order: starts on a random shape, then draws from a shuffled "bag" so every shape
 *   appears once before any repeats, reshuffled each round, never the same shape twice in a
 *   row. A new sequence is made each time the shape appears on screen.
 */
private class ShapeSequence(private val random: Random?) {
    private val count = CycleShapes.size
    private val bag = ArrayDeque<Int>()

    var current by mutableIntStateOf(random?.nextInt(count) ?: 0)
        private set
    var next by mutableIntStateOf(pick(current))
        private set

    fun advance() {
        current = next
        next = pick(current)
    }

    private fun pick(after: Int): Int {
        if (random == null) return (after + 1) % count
        if (bag.isEmpty()) bag.addAll((0 until count).filter { it != after }.shuffled(random))
        return bag.removeFirst()
    }
}

/**
 * A decorative shape that looks like a loading indicator, but isn't one: it turns clockwise
 * and every [SHAPE_MILLIS] twists into the next shape. With [randomOrder] the shapes come in
 * a fresh random order each time it appears, and it starts at a random moment and angle so
 * several on one screen don't move in step. Purely decoration, so screen readers skip it.
 * With Reduce motion it holds still on its first shape.
 */
@Composable
fun ShapeCycleArt(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 96.dp,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    randomOrder: Boolean = false,
    iconScale: Float = 0.4f,
) {
    val reduced = LocalReducedMotion.current
    val random = remember(randomOrder) { if (randomOrder) Random(System.nanoTime()) else null }
    val sequence = remember(randomOrder) { ShapeSequence(random) }
    val morph = remember { Animatable(0f) }
    val twist = remember { Animatable(random?.nextFloat()?.times(360f) ?: 0f) }
    val path = remember { Path() }

    // Pauses (where it is) while the app is idle, and carries on at the next touch.
    val active = LocalAmbientMotion.current
    val started = remember { StartedFlag() }
    LaunchedEffect(reduced, sequence, active) {
        if (reduced) {
            morph.snapTo(0f)
            return@LaunchedEffect
        }
        if (!active) return@LaunchedEffect
        // Paused part-way through a morph: finish it first.
        if (morph.value > 0f) {
            morph.animateTo(1f, tween(((1f - morph.value) * MORPH_MILLIS).toInt().coerceAtLeast(1), easing = Emphasized))
            sequence.advance()
            morph.snapTo(0f)
            twist.snapTo(twist.value % 360f)
        }
        // Random shapes start part-way through a turn, so they don't all morph together.
        if (!started.value) {
            started.value = true
            random?.let { delay(it.nextLong(SHAPE_MILLIS.toLong())) }
        }
        while (true) {
            delay((SHAPE_MILLIS - MORPH_MILLIS).toLong()) // hold the current shape
            launch { twist.animateTo(twist.value + TWIST_DEGREES, tween(MORPH_MILLIS, easing = Emphasized)) }
            morph.animateTo(1f, tween(MORPH_MILLIS, easing = Emphasized))
            // Arrived: the next shape becomes the current one, ready for its own turn.
            sequence.advance()
            morph.snapTo(0f)
            twist.snapTo(twist.value % 360f)
        }
    }

    // Steady turn underneath everything; also pauses while the app is idle.
    val spinAngle = remember { Animatable(0f) }
    LaunchedEffect(reduced, active) {
        if (reduced || !active) return@LaunchedEffect
        while (true) {
            val start = spinAngle.value % 360f
            spinAngle.snapTo(start)
            spinAngle.animateTo(360f, tween(((360f - start) / 360f * SPIN_MILLIS).toInt().coerceAtLeast(1), easing = LinearEasing))
            spinAngle.snapTo(0f)
        }
    }
    val spin = if (reduced) null else spinAngle.asState()

    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(
            Modifier
                .fillMaxSize()
                .graphicsLayer { rotationZ = (spin?.value ?: 0f) + twist.value },
        ) {
            val outline = morphBetween(sequence.current, sequence.next)
                .toPath(morph.value, Rect(Offset.Zero, this.size), path)
            drawPath(outline, containerColor)
        }
        // The icon stays upright while the shape turns around it.
        Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(size * iconScale))
    }
}
