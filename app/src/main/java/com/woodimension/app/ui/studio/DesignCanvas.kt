package com.woodimension.app.ui.studio

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.unit.Density
import com.woodimension.app.data.model.ProductSizeGuesses
import com.woodimension.app.data.model.TextFit
import com.woodimension.app.data.model.pieceSize
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.woodimension.app.data.model.DecorativePattern
import com.woodimension.app.data.model.Design
import com.woodimension.app.data.model.DesignShape
import com.woodimension.app.data.model.EngravingFont
import com.woodimension.app.data.model.ProductCategory
import com.woodimension.app.data.model.WoodType
import com.woodimension.app.designsystem.component.WoodGrain
import com.woodimension.app.designsystem.component.cachedWoodGrain
import com.woodimension.app.designsystem.component.drawWoodGrain
import com.woodimension.app.designsystem.shapes.OrganicShapes
import com.woodimension.app.designsystem.shapes.toPath
import com.woodimension.app.designsystem.theme.WoodBrand
import com.woodimension.app.designsystem.theme.rememberBrandFontFamily
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

fun EngravingFont.toFontFamily(brand: FontFamily): FontFamily = when (this) {
    EngravingFont.Rounded -> brand
    EngravingFont.Classic -> FontFamily.Serif
    EngravingFont.Modern -> FontFamily.SansSerif
    EngravingFont.Typewriter -> FontFamily.Monospace
    EngravingFont.Script -> FontFamily.Cursive
}

private fun WoodType.colors(): Pair<Color, Color> = when (this) {
    WoodType.Birch -> WoodBrand.BirchWood to WoodBrand.BirchGrain
    WoodType.Spruce -> WoodBrand.SpruceWood to WoodBrand.SpruceGrain
}

/**
 * Real-time 2D preview of a design, drawn with Compose Canvas APIs: simulated wood grain,
 * laser-cut edge, engraved text with burn shading, decorative patterns and hardware.
 * When [onDragText] is set, dragging moves the text (fractions of the product size).
 */
@Composable
fun DesignPreview(
    design: Design,
    modifier: Modifier = Modifier,
    holeColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    onDragText: ((dx: Float, dy: Float) -> Unit)? = null,
) {
    val measurer = rememberTextMeasurer()
    val fontFamily = design.font.toFontFamily(rememberBrandFontFamily())
    val dragHandler by rememberUpdatedState(onDragText)
    val description = buildString {
        append("${design.shape.displayName} ${design.category.shortName.lowercase()} in ${design.wood.displayName}")
        if (design.text.isNotBlank()) append(", engraved with \"${design.text}\"")
        if (design.pattern != DecorativePattern.None) append(", ${design.pattern.displayName.lowercase()} pattern")
    }

    val gestureModifier = if (onDragText != null) {
        Modifier.pointerInput(Unit) {
            detectDragGestures { change, dragAmount ->
                change.consume()
                val scale = min(size.width, size.height) * 0.72f
                dragHandler?.invoke(dragAmount.x / scale, dragAmount.y / scale)
            }
        }
    } else {
        Modifier
    }

    // The wood itself (shadow, cord, grain, vignette) depends only on the shape, product and
    // wood. It's drawn into its own cached layer, so dragging or editing the text (and sliding
    // the whole screen during a transition) just reuses the finished image instead of redrawing
    // every grain line each frame.
    val shape = design.shape
    val category = design.category
    val wood = design.wood
    val woodLayer = remember(shape, category, wood) {
        Modifier
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithCache {
                val layout = layoutFor(design, size) // only the bounds and hole are used here
                val grain = cachedWoodGrain(layout.bounds, seed = shape.ordinal * 13 + category.ordinal + 5)
                val outline = shape.outline(layout.bounds)
                val (base, grainColor) = wood.colors()
                onDrawBehind { drawWoodBody(category, layout, grain, outline, base, grainColor) }
            }
    }

    Box(
        modifier
            .semantics { contentDescription = description }
            .then(gestureModifier),
    ) {
        Spacer(Modifier.fillMaxSize().then(woodLayer))
        // Pattern, engraved text, charred edge, hole and ring: redrawn as the design changes.
        Spacer(
            Modifier
                .fillMaxSize()
                .drawWithCache {
                    val layout = layoutFor(design, size)
                    val outline = design.shape.outline(layout.bounds)
                    val text = design.text.ifBlank { "Your text" }
                    val textLayout = measurer.measure(
                        text = text,
                        style = TextStyle(
                            fontFamily = fontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = (layout.fontPx * design.textSize.scale).toSp(),
                            textAlign = TextAlign.Center,
                        ),
                        overflow = TextOverflow.Ellipsis,
                        maxLines = 2,
                        constraints = Constraints(maxWidth = max(1, layout.maxTextWidth.toInt())),
                    )
                    onDrawBehind {
                        drawDetails(design, layout, outline, textLayout, holeColor, placeholder = design.text.isBlank())
                    }
                },
        )
    }
}

private class DesignLayout(
    val bounds: Rect,
    val hole: Offset?,
    val holeRadius: Float,
    val ringCenter: Offset?,
    val ringRadius: Float,
    val textCenter: Offset,
    val fontPx: Float,
    val maxTextWidth: Float,
    val rotateText: Boolean,
)

/** Where the text sits, as fractions of a square preview's width and height (for zooming in on it). */
internal fun textCentreFraction(design: Design): Offset = layoutFor(design, Size(1000f, 1000f)).textCenter / 1000f

/** How much of the preview's shorter side the piece's longest side takes up. */
internal fun pieceFraction(category: ProductCategory): Float = when (category) {
    ProductCategory.Keychain -> 0.7f
    ProductCategory.Bookmark -> 0.84f
    else -> 0.8f
}

private fun layoutFor(design: Design, size: Size): DesignLayout {
    val s = min(size.width, size.height)
    val keychain = design.category == ProductCategory.Keychain
    val bookmark = design.category == ProductCategory.Bookmark
    val tag = design.shape == DesignShape.Tag
    val box = pieceFraction(design.category) * s
    val aspect = design.shape.aspect
    val w = if (aspect >= 1f) box else box * aspect
    val h = if (aspect >= 1f) box / aspect else box
    val center = when {
        keychain && tag -> Offset(size.width * 0.56f, size.height * 0.5f)
        keychain -> Offset(size.width * 0.5f, size.height * 0.57f)
        bookmark -> Offset(size.width * 0.5f, size.height * 0.53f)
        else -> Offset(size.width / 2f, size.height / 2f)
    }
    val bounds = Rect(center.x - w / 2f, center.y - h / 2f, center.x + w / 2f, center.y + h / 2f)

    var hole: Offset? = null
    var holeRadius = 0f
    var ringCenter: Offset? = null
    var ringRadius = 0f
    var textBase = bounds.center
    when {
        keychain && tag -> {
            holeRadius = h * 0.1f
            hole = Offset(bounds.left + h * 0.28f, bounds.center.y)
            ringRadius = holeRadius * 2.4f
            ringCenter = Offset(hole.x - ringRadius * 0.8f, hole.y)
            textBase = Offset(bounds.center.x + h * 0.16f, bounds.center.y)
        }
        keychain -> {
            holeRadius = min(w, h) * 0.07f
            hole = if (design.shape == DesignShape.Heart) {
                Offset(bounds.left + w * 0.26f, bounds.top + h * 0.2f)
            } else {
                Offset(bounds.center.x, bounds.top + h * 0.2f)
            }
            ringRadius = holeRadius * 2.4f
            ringCenter = Offset(hole.x, hole.y - ringRadius * 0.8f)
            textBase = Offset(bounds.center.x, bounds.center.y + h * 0.07f)
        }
        bookmark -> {
            holeRadius = w * 0.11f
            hole = Offset(bounds.center.x, bounds.top + w * 0.5f)
            textBase = Offset(bounds.center.x, bounds.center.y + w * 0.3f)
        }
    }
    val textCenter = Offset(
        textBase.x + design.textOffsetX * w,
        textBase.y + design.textOffsetY * h,
    )
    val fontPx = when {
        tag -> h * 0.3f
        bookmark -> w * 0.4f
        else -> min(w, h) * 0.19f
    }
    val maxTextWidth = when {
        tag -> w * 0.62f
        bookmark -> h * 0.66f
        else -> w * 0.8f
    }
    return DesignLayout(bounds, hole, holeRadius, ringCenter, ringRadius, textCenter, fontPx, maxTextWidth, rotateText = bookmark)
}

/**
 * The design drawn on its own, square [sidePx] across, exactly as the preview draws it but without the key ring (for
 * AR, where the piece is cut out and a painted ring would sit on the wood).
 */
internal fun renderPieceImage(design: Design, sidePx: Int, measurer: TextMeasurer, fontFamily: FontFamily, density: Density): ImageBitmap {
    val size = Size(sidePx.toFloat(), sidePx.toFloat())
    val image = ImageBitmap(sidePx, sidePx)
    val layout = layoutFor(design, size)
    val outline = design.shape.outline(layout.bounds)
    val (base, grainColor) = design.wood.colors()
    val grain = cachedWoodGrain(layout.bounds, seed = design.shape.ordinal * 13 + design.category.ordinal + 5)
    val textLayout = measurer.measure(
        text = design.text.ifBlank { "Your text" },
        style = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = with(density) { (layout.fontPx * design.textSize.scale).toSp() },
            textAlign = TextAlign.Center,
        ),
        overflow = TextOverflow.Ellipsis,
        maxLines = 2,
        constraints = Constraints(maxWidth = max(1, layout.maxTextWidth.toInt())),
        density = density,
    )
    androidx.compose.ui.graphics.drawscope.CanvasDrawScope().draw(density, androidx.compose.ui.unit.LayoutDirection.Ltr, androidx.compose.ui.graphics.Canvas(image), size) {
        drawWoodBody(design.category, layout, grain, outline, base, grainColor)
        drawDetails(design, layout, outline, textLayout, Color.Transparent, placeholder = design.text.isBlank(), showRing = false)
    }
    return image
}

/**
 * Where the piece sits in a preview of [size], and its outline with any hole cut out (for AR: the design is cut to
 * exactly this shape, so the ring, shadow and background around it are left behind).
 */
internal fun pieceCutout(design: Design, size: Size): Pair<Rect, Path> {
    val layout = layoutFor(design, size)
    val outline = design.shape.outline(layout.bounds)
    val hole = layout.hole ?: return layout.bounds to outline
    val holePath = Path().apply { addOval(Rect(hole, layout.holeRadius)) }
    return layout.bounds to Path.combine(androidx.compose.ui.graphics.PathOperation.Difference, outline, holePath)
}

/** Product outline for a Creative Studio shape inside [bounds]. */
fun DesignShape.outline(bounds: Rect): Path {
    val l = bounds.left
    val t = bounds.top
    val w = bounds.width
    val h = bounds.height
    fun px(x: Float) = l + x * w
    fun py(y: Float) = t + y * h
    return when (this) {
        DesignShape.Tag -> Path().apply { addRoundRect(RoundRect(bounds, CornerRadius(h * 0.3f))) }
        DesignShape.Circle -> Path().apply { addOval(bounds) }
        DesignShape.Hexagon -> OrganicShapes.Hexagon.toPath(bounds)
        DesignShape.Flower -> OrganicShapes.Flower.toPath(bounds)
        DesignShape.Square -> OrganicShapes.Squircle.toPath(bounds)
        DesignShape.Bookmark -> Path().apply { addRoundRect(RoundRect(bounds, CornerRadius(w * 0.14f))) }
        DesignShape.ArchBookmark -> Path().apply {
            moveTo(l, t + h)
            lineTo(l, t + w / 2f)
            arcTo(Rect(l, t, l + w, t + w), 180f, 180f, false)
            lineTo(l + w, t + h)
            close()
        }
        DesignShape.Shield -> Path().apply {
            moveTo(px(0.5f), py(0f))
            cubicTo(px(0.66f), py(0.07f), px(0.84f), py(0.09f), px(1f), py(0.08f))
            lineTo(px(1f), py(0.45f))
            cubicTo(px(1f), py(0.72f), px(0.74f), py(0.9f), px(0.5f), py(1f))
            cubicTo(px(0.26f), py(0.9f), px(0f), py(0.72f), px(0f), py(0.45f))
            lineTo(px(0f), py(0.08f))
            cubicTo(px(0.16f), py(0.09f), px(0.34f), py(0.07f), px(0.5f), py(0f))
            close()
        }
        DesignShape.Heart -> Path().apply {
            moveTo(px(0.5f), py(0.3f))
            cubicTo(px(0.5f), py(0.12f), px(0.32f), py(0f), px(0.2f), py(0f))
            cubicTo(px(0.07f), py(0f), px(0f), py(0.12f), px(0f), py(0.27f))
            cubicTo(px(0f), py(0.55f), px(0.3f), py(0.75f), px(0.5f), py(1f))
            cubicTo(px(0.7f), py(0.75f), px(1f), py(0.55f), px(1f), py(0.27f))
            cubicTo(px(1f), py(0.12f), px(0.93f), py(0f), px(0.8f), py(0f))
            cubicTo(px(0.68f), py(0f), px(0.5f), py(0.12f), px(0.5f), py(0.3f))
            close()
        }
    }
}

/** The wood piece itself: drop shadow, bookmark cord, grain and vignette (the cached layer). */
private fun DrawScope.drawWoodBody(
    category: ProductCategory,
    layout: DesignLayout,
    grain: WoodGrain,
    outline: Path,
    base: Color,
    grainColor: Color,
) {
    val bounds = layout.bounds

    // Soft drop shadow.
    translate(top = 6.dp.toPx(), left = 2.dp.toPx()) {
        drawPath(outline, Color.Black.copy(alpha = 0.16f))
    }

    // Bookmark cord, drawn behind the wood.
    val hole = layout.hole
    if (category == ProductCategory.Bookmark && hole != null) {
        val cord = Path().apply {
            moveTo(hole.x, hole.y)
            cubicTo(hole.x - bounds.width * 1.4f, hole.y - bounds.width * 1.6f, hole.x + bounds.width * 1.6f, hole.y - bounds.width * 2.2f, hole.x + bounds.width * 0.4f, hole.y - bounds.width * 2.6f)
        }
        drawPath(cord, WoodBrand.ForestGreen, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
    }

    clipPath(outline) {
        drawWoodGrain(grain, base, grainColor)
        // Gentle vignette so the piece reads as a solid object.
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.12f)),
                center = bounds.center,
                radius = max(bounds.width, bounds.height) * 0.75f,
            ),
            topLeft = bounds.topLeft,
            size = bounds.size,
        )
    }
}

/** Everything on top of the wood: pattern, engraved text, charred edge, hole and ring. */
private fun DrawScope.drawDetails(
    design: Design,
    layout: DesignLayout,
    outline: Path,
    textLayout: TextLayoutResult,
    holeColor: Color,
    placeholder: Boolean,
    showRing: Boolean = true,
) {
    val burn = WoodBrand.Burn
    val hole = layout.hole

    clipPath(outline) {
        drawPattern(design, layout, burn.copy(alpha = design.depth.alpha * 0.55f))
        drawEngravedText(layout, textLayout, design, burn, placeholder)
    }

    // Laser-cut edges are slightly charred.
    drawPath(outline, WoodBrand.BurntEdge, style = Stroke(width = 2.dp.toPx()))

    if (hole != null) {
        drawCircle(holeColor, radius = layout.holeRadius, center = hole)
        drawCircle(WoodBrand.BurntEdge, radius = layout.holeRadius, center = hole, style = Stroke(width = 1.5.dp.toPx()))
    }
    val ring = layout.ringCenter?.takeIf { showRing }
    if (ring != null) {
        drawCircle(
            brush = Brush.linearGradient(
                listOf(Color(0xFFEDEDED), Color(0xFF8A8A8A), Color(0xFFF7F7F7), Color(0xFF6F6F6F)),
                start = Offset(ring.x - layout.ringRadius, ring.y - layout.ringRadius),
                end = Offset(ring.x + layout.ringRadius, ring.y + layout.ringRadius),
            ),
            radius = layout.ringRadius,
            center = ring,
            style = Stroke(width = layout.ringRadius * 0.2f),
        )
    }
}

private fun DrawScope.drawEngravedText(
    layout: DesignLayout,
    textLayout: TextLayoutResult,
    design: Design,
    burn: Color,
    placeholder: Boolean,
) {
    val topLeft = Offset(
        layout.textCenter.x - textLayout.size.width / 2f,
        layout.textCenter.y - textLayout.size.height / 2f,
    )
    val draw: DrawScope.() -> Unit = {
        if (placeholder) {
            drawText(textLayout, color = burn.copy(alpha = 0.25f), topLeft = topLeft)
        } else {
            if (design.depth.glow > 0f) {
                drawText(
                    textLayout,
                    color = burn.copy(alpha = 0.3f),
                    topLeft = topLeft,
                    shadow = Shadow(burn.copy(alpha = 0.55f), Offset.Zero, blurRadius = design.depth.glow * density),
                )
            }
            // Light catching the lower lip of the engraving.
            drawText(textLayout, color = Color.White.copy(alpha = 0.35f), topLeft = topLeft + Offset(0f, 1.2.dp.toPx()))
            // Deeper cuts throw a little shadow from their upper wall.
            if (design.depth.glow > 0f) {
                drawText(textLayout, color = Color.Black.copy(alpha = 0.06f * design.depth.glow), topLeft = topLeft - Offset(0f, 0.8.dp.toPx()))
            }
            drawText(textLayout, color = burn.copy(alpha = design.depth.alpha), topLeft = topLeft)
        }
    }
    if (layout.rotateText) rotate(-90f, pivot = layout.textCenter) { draw() } else draw()
}

private fun DrawScope.drawPattern(design: Design, layout: DesignLayout, color: Color) {
    val b = layout.bounds
    val m = min(b.width, b.height)
    val stroke = max(1.dp.toPx(), m * 0.012f)
    when (design.pattern) {
        DecorativePattern.None -> Unit
        DecorativePattern.Border -> {
            val inset = m * 0.08f
            val inner = Rect(b.left + inset, b.top + inset, b.right - inset, b.bottom - inset)
            drawPath(
                design.shape.outline(inner),
                color,
                style = Stroke(width = stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(m * 0.05f, m * 0.03f))),
            )
        }
        DecorativePattern.Dots -> {
            val gap = m * 0.1f
            var y = b.top + gap / 2
            while (y < b.bottom) {
                var x = b.left + gap / 2
                while (x < b.right) {
                    if ((Offset(x, y) - layout.textCenter).getDistance() > m * 0.24f) {
                        drawCircle(color, radius = m * 0.013f, center = Offset(x, y))
                    }
                    x += gap
                }
                y += gap
            }
        }
        DecorativePattern.Stars -> {
            val random = Random(design.shape.ordinal + 99)
            repeat(16) {
                val p = Offset(b.left + random.nextFloat() * b.width, b.top + random.nextFloat() * b.height)
                if ((p - layout.textCenter).getDistance() > m * 0.26f) {
                    drawPath(starPath(p, m * (0.03f + random.nextFloat() * 0.025f)), color)
                }
            }
        }
        DecorativePattern.Waves -> {
            val rows = listOf(0.14f, 0.22f, 0.78f, 0.86f)
            rows.forEach { fraction ->
                val y0 = b.top + b.height * fraction
                val path = Path()
                var x = b.left
                path.moveTo(x, y0)
                while (x <= b.right) {
                    path.lineTo(x, y0 + sin((x - b.left) / b.width * 4f * PI.toFloat()) * m * 0.025f)
                    x += 3f
                }
                drawPath(path, color, style = Stroke(width = stroke, cap = StrokeCap.Round))
            }
        }
        DecorativePattern.Leaves -> {
            val vineY = b.bottom - b.height * 0.2f
            val vine = Path()
            var x = b.left
            vine.moveTo(x, vineY)
            while (x <= b.right) {
                vine.lineTo(x, vineY + sin((x - b.left) / b.width * 3f * PI.toFloat()) * m * 0.03f)
                x += 3f
            }
            drawPath(vine, color, style = Stroke(width = stroke, cap = StrokeCap.Round))
            val leafCount = 7
            for (i in 0 until leafCount) {
                val lx = b.left + b.width * (i + 0.5f) / leafCount
                val ly = vineY + sin((lx - b.left) / b.width * 3f * PI.toFloat()) * m * 0.03f
                val up = i % 2 == 0
                val leafW = m * 0.1f
                val leafH = m * 0.045f
                rotate(if (up) -35f else 35f, pivot = Offset(lx, ly)) {
                    drawOval(
                        color,
                        topLeft = Offset(lx, if (up) ly - leafH else ly),
                        size = Size(leafW, leafH),
                    )
                }
            }
        }
    }
}

private fun starPath(center: Offset, radius: Float): Path {
    val path = Path()
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) radius else radius * 0.45f
        val angle = -PI / 2 + i * PI / 5
        val x = center.x + (r * kotlin.math.cos(angle)).toFloat()
        val y = center.y + (r * kotlin.math.sin(angle)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

/**
 * Measures where the engraved text sits on the real piece (approximate sizes from
 * [ProductSizeGuesses]), for Studio's size advice. Lays the text out exactly as [DesignPreview]
 * does, on a reference canvas; everything scales with the canvas, so the size doesn't matter.
 */
fun measureTextFit(design: Design, measurer: TextMeasurer, fontFamily: FontFamily, density: Density): TextFit {
    val canvas = 1000f
    val layout = layoutFor(design, Size(canvas, canvas))
    val piece = design.pieceSize()
    val mmPerPx = max(piece.widthMm, piece.heightMm) / max(layout.bounds.width, layout.bounds.height)
    val fontPx = layout.fontPx * design.textSize.scale
    val result = measurer.measure(
        text = design.text.ifBlank { "Your text" },
        style = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = with(density) { fontPx.toSp() },
            textAlign = TextAlign.Center,
        ),
        overflow = TextOverflow.Ellipsis,
        maxLines = 2,
        constraints = Constraints(maxWidth = max(1, layout.maxTextWidth.toInt())),
        density = density,
    )
    val lines = result.lineCount
    val cutOff = result.hasVisualOverflow || (lines > 0 && result.isLineEllipsized(lines - 1))
    val shown = design.text.ifBlank { "Your text" }
    // A line that ends between two letters has broken a word in two.
    val wordSplit = (0 until lines - 1).any { line ->
        val end = result.getLineEnd(line)
        end in 1 until shown.length && shown[end - 1].isLetterOrDigit() && shown[end].isLetterOrDigit()
    }
    // The inked area: the widest line, and the lines' height without the space above and below letters.
    val inkWidth = (0 until lines).maxOfOrNull { result.getLineRight(it) - result.getLineLeft(it) } ?: 0f
    val inkHeight = if (lines > 0) (result.getLineBottom(lines - 1) - result.getLineTop(0)) * 0.8f else 0f
    val halfW = (if (layout.rotateText) inkHeight else inkWidth) / 2f
    val halfH = (if (layout.rotateText) inkWidth else inkHeight) / 2f
    val c = layout.textCenter
    val points = listOf(
        Offset(c.x - halfW, c.y - halfH), Offset(c.x, c.y - halfH), Offset(c.x + halfW, c.y - halfH),
        Offset(c.x - halfW, c.y), Offset(c.x + halfW, c.y),
        Offset(c.x - halfW, c.y + halfH), Offset(c.x, c.y + halfH), Offset(c.x + halfW, c.y + halfH),
    )
    val margin = ProductSizeGuesses.EDGE_MARGIN_MM / mmPerPx
    val b = layout.bounds
    val inner = Rect(b.left + margin, b.top + margin, b.right - margin, b.bottom - margin)
    val region = android.graphics.Region().apply {
        setPath(design.shape.outline(inner).asAndroidPath(), android.graphics.Region(0, 0, canvas.toInt(), canvas.toInt()))
    }
    val nearEdge = points.any { !region.contains(it.x.toInt(), it.y.toInt()) }
    val hole = layout.hole
    val nearHole = hole != null && run {
        val dx = max(0f, max(c.x - halfW - hole.x, hole.x - (c.x + halfW)))
        val dy = max(0f, max(c.y - halfH - hole.y, hole.y - (c.y + halfH)))
        kotlin.math.sqrt(dx * dx + dy * dy) < layout.holeRadius + margin
    }
    return TextFit(
        letterHeightMm = fontPx * 0.7f * mmPerPx,
        cutOff = cutOff,
        nearEdge = nearEdge,
        nearHole = nearHole,
        wordSplit = wordSplit,
    )
}
