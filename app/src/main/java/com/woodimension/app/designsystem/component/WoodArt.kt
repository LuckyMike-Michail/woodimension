package com.woodimension.app.designsystem.component

import androidx.compose.ui.semantics.stateDescription

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.runtime.State
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import com.woodimension.app.data.model.ProductCategory
import com.woodimension.app.data.model.ProductImageSource
import com.woodimension.app.designsystem.shapes.OrganicShape
import com.woodimension.app.designsystem.shapes.OrganicShapes
import com.woodimension.app.designsystem.shapes.toPath
import com.woodimension.app.designsystem.theme.LocalAmbientMotion
import com.woodimension.app.designsystem.theme.LocalReducedMotion
import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.LaunchedEffect
import com.woodimension.app.designsystem.theme.WoodBrand
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

// ---------------------------------------------------------------------------------------
// Simulated wood grain
// ---------------------------------------------------------------------------------------

/** Pre-computed grain strokes so grain can be cached and redrawn cheaply. */
class WoodGrain internal constructor(
    internal val strokes: List<GrainStroke>,
    internal val knots: List<GrainKnot>,
    internal val bounds: Rect,
)

internal class GrainStroke(val path: Path, val alpha: Float, val width: Float)
internal class GrainKnot(val center: Offset, val radius: Float)

fun buildWoodGrain(bounds: Rect, seed: Int, lineCount: Int = 26): WoodGrain {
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
            val y = baseY + sin(t * frequency + phase) * amplitude +
                sin(t * frequency * 2.7f + phase * 1.3f) * amplitude * 0.35f
            if (first) path.moveTo(x, y) else path.lineTo(x, y)
            first = false
            x += step
        }
        GrainStroke(path, alpha = 0.08f + random.nextFloat() * 0.22f, width = 0.6f + random.nextFloat() * 2f)
    }
    val knots = if (random.nextFloat() > 0.35f) {
        listOf(
            GrainKnot(
                center = Offset(
                    bounds.left + bounds.width * (0.2f + random.nextFloat() * 0.6f),
                    bounds.top + bounds.height * (0.2f + random.nextFloat() * 0.6f),
                ),
                radius = min(bounds.width, bounds.height) * (0.03f + random.nextFloat() * 0.03f),
            ),
        )
    } else {
        emptyList()
    }
    return WoodGrain(strokes, knots, bounds)
}

fun DrawScope.drawWoodGrain(grain: WoodGrain, base: Color, grainColor: Color) {
    val b = grain.bounds
    drawRect(
        brush = Brush.verticalGradient(
            listOf(lerp(base, Color.White, 0.08f), base, lerp(base, Color.Black, 0.05f)),
            startY = b.top,
            endY = b.bottom,
        ),
        topLeft = b.topLeft,
        size = b.size,
    )
    grain.strokes.forEach { s ->
        drawPath(s.path, grainColor.copy(alpha = s.alpha), style = Stroke(width = s.width, cap = StrokeCap.Round))
    }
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

private data class GrainKey(val left: Int, val top: Int, val width: Int, val height: Int, val seed: Int)

/** Recently built grain, so returning to a screen doesn't rebuild every grain line. */
private val grainCache = object : LinkedHashMap<GrainKey, WoodGrain>(32, 0.75f, true) {
    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<GrainKey, WoodGrain>?): Boolean = size > 64
}

/** Wood grain for [bounds], reused if it was built before (it depends only on bounds and seed). */
fun cachedWoodGrain(bounds: Rect, seed: Int): WoodGrain = synchronized(grainCache) {
    val key = GrainKey(bounds.left.toInt(), bounds.top.toInt(), bounds.width.toInt(), bounds.height.toInt(), seed)
    grainCache.getOrPut(key) { buildWoodGrain(bounds, seed) }
}

private fun cachedWoodGrain(size: Size, seed: Int): WoodGrain = cachedWoodGrain(Rect(Offset.Zero, size), seed)

/**
 * Fills the element with simulated wood grain. The grain is drawn once into its own cached
 * layer (an off-screen image), so screen transitions, scrolling and animations elsewhere just
 * move that image instead of redrawing its many grain lines and knot rings every frame.
 */
fun Modifier.woodGrain(base: Color, grainColor: Color, seed: Int): Modifier = graphicsLayer {
    compositingStrategy = CompositingStrategy.Offscreen
}.drawWithCache {
    val grain = cachedWoodGrain(size, seed)
    onDrawBehind { drawWoodGrain(grain, base, grainColor) }
}

// ---------------------------------------------------------------------------------------
// Product imagery
// ---------------------------------------------------------------------------------------

private val categoryPolygons = listOf(
    OrganicShapes.Cookie, OrganicShapes.Flower, OrganicShapes.Clover, OrganicShapes.Sunny,
    OrganicShapes.Hexagon, OrganicShapes.Squircle, OrganicShapes.Burst, OrganicShapes.Pentagon,
)

/**
 * Reusable product picture for cards and detail screens.
 *
 * Shows the photograph from [source] when there is one ([ProductImageSource.Resource]). With
 * no photograph, or a [ProductImageSource.Remote] one (no downloader yet), it draws placeholder
 * artwork instead: wood grain plus the category icon in an organic shape. Placeholders are
 * never presented as photos: [showPlaceholderLabel] adds a "Sample artwork" tag, and screen
 * readers hear "placeholder artwork".
 *
 * @param contentDescription what the photo shows, for screen readers. Null for decorative use
 * (e.g. a card whose title already names the product).
 */
@Composable
fun ProductImage(
    category: ProductCategory,
    modifier: Modifier = Modifier,
    source: ProductImageSource = ProductImageSource.None,
    shape: Shape = MaterialTheme.shapes.large,
    showPlaceholderLabel: Boolean = false,
    contentDescription: String? = null,
) {
    val description = contentDescription?.let { if (source.isPhotograph) it else "$it, placeholder artwork" }
    Box(
        modifier
            .clip(shape)
            .then(if (description != null) Modifier.semantics { this.contentDescription = description } else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        if (source is ProductImageSource.Resource) {
            Image(
                painter = painterResource(source.resId),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(Modifier.fillMaxSize().woodGrain(WoodBrand.BirchWood, WoodBrand.BirchGrain, seed = category.ordinal * 31 + 7))
            val polygon = categoryPolygons[category.ordinal % categoryPolygons.size]
            Box(
                Modifier
                    .fillMaxHeight(0.52f)
                    .aspectRatio(1f)
                    .clip(OrganicShape(polygon))
                    .background(WoodBrand.Terracotta),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    category.icon,
                    contentDescription = null,
                    tint = WoodBrand.BirchCream,
                    modifier = Modifier.fillMaxSize(0.46f),
                )
            }
            if (showPlaceholderLabel) {
                Tag(
                    text = "Sample artwork",
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp),
                    containerColor = Color.Black.copy(alpha = 0.45f),
                    contentColor = Color.White,
                )
            }
        }
    }
}

/** A small wood sample, used in the Wood Library and Creative Studio. */
@Composable
fun WoodSwatch(base: Color, grain: Color, seed: Int, modifier: Modifier = Modifier, shape: Shape = MaterialTheme.shapes.medium) {
    Box(modifier.clip(shape).woodGrain(base, grain, seed))
}

// ---------------------------------------------------------------------------------------
// Brand mark and morphing blobs
// ---------------------------------------------------------------------------------------

/**
 * A slow, endless turn (one full turn per [durationMillis]). Pauses where it is while the app
 * is idle ([LocalAmbientMotion]) and carries on from the same angle at the next touch.
 */
@Composable
private fun rememberSlowSpin(durationMillis: Int): State<Float>? {
    if (LocalReducedMotion.current) return null
    val active = LocalAmbientMotion.current
    val angle = remember { Animatable(0f) }
    LaunchedEffect(active) {
        if (!active) return@LaunchedEffect
        while (true) {
            val start = angle.value % 360f
            angle.snapTo(start)
            // The rest of this turn at the usual speed, so resuming mid-turn doesn't speed up.
            angle.animateTo(360f, tween(((360f - start) / 360f * durationMillis).toInt().coerceAtLeast(1), easing = LinearEasing))
            angle.snapTo(0f)
        }
    }
    return angle.asState()
}

/** Woodimension mark: a slowly turning shape (the 8-leaf clover by default) with an upright "W". Static when Reduce motion is on. */
@Composable
fun BrandMark(
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    color: Color = WoodBrand.Terracotta,
    letterColor: Color = WoodBrand.BirchCream,
    /** The outline; the 8-leaf clover unless a screen picks another. The speed of the turn doesn't depend on it. */
    polygon: androidx.graphics.shapes.RoundedPolygon = OrganicShapes.Clover8Leaf,
) {
    val clover = polygon
    val spin = rememberSlowSpin(26_000) // one full turn every 26 seconds
    val letterSize = with(LocalDensity.current) { (size * 0.44f).toSp() }
    Box(
        modifier
            .size(size)
            .semantics { contentDescription = "Woodimension logo" },
        contentAlignment = Alignment.Center,
    ) {
        // The outline is built once; spinning only rotates its layer on the GPU, so nothing
        // is rebuilt or redrawn per frame.
        Spacer(
            Modifier
                .fillMaxSize()
                .graphicsLayer { rotationZ = spin?.value ?: 0f }
                .drawWithCache {
                    val path = clover.toPath(Rect(Offset.Zero, this.size))
                    onDrawBehind { drawPath(path, color) }
                },
        )
        Text(
            "W",
            color = letterColor,
            style = MaterialTheme.typography.titleLarge.copy(fontSize = letterSize, fontWeight = FontWeight.Bold),
        )
    }
}

/**
 * An icon in a shape that turns and twists through circles, cookies and clovers, like the
 * empty Collection screen, but in a fresh random order every time it appears.
 */
@Composable
fun MorphingIconBlob(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
) {
    ShapeCycleArt(
        icon = icon,
        modifier = modifier,
        size = size,
        containerColor = containerColor,
        contentColor = contentColor,
        randomOrder = true,
        iconScale = 0.42f,
    )
}

/** An icon sitting in a static four-leaf clover shape (used for the Appearance entry). */
@Composable
fun CloverIcon(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    containerColor: Color = MaterialTheme.colorScheme.tertiaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onTertiaryContainer,
) {
    Box(
        modifier
            .size(size)
            .clip(OrganicShape(OrganicShapes.Clover, rotationDegrees = 45f))
            .background(containerColor),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(size * 0.5f))
    }
}

/**
 * Material 3 Expressive loading indicator (morphing shapes). With Reduce motion (or Android's
 * Remove animations) it holds one still shape instead of morphing.
 */
@Composable
fun WoodLoadingIndicator(modifier: Modifier = Modifier, contained: Boolean = true) {
    val still = com.woodimension.app.designsystem.theme.LocalReducedMotion.current
    when {
        still && contained -> ContainedLoadingIndicator(progress = { 0.5f }, modifier = modifier.semantics { stateDescription = "Loading" })
        still -> LoadingIndicator(progress = { 0.5f }, modifier = modifier.semantics { stateDescription = "Loading" })
        contained -> ContainedLoadingIndicator(modifier = modifier)
        else -> LoadingIndicator(modifier = modifier)
    }
}
