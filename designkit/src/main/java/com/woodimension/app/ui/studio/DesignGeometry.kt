package com.woodimension.app.ui.studio

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.text.font.FontFamily
import com.woodimension.app.data.model.DecorativePattern
import com.woodimension.app.data.model.Design
import com.woodimension.app.data.model.DesignShape
import com.woodimension.app.data.model.EngravingFont
import com.woodimension.app.data.model.ProductCategory
import com.woodimension.app.data.model.KeychainSizes
import com.woodimension.app.data.model.ProductSizeGuesses
import com.woodimension.app.data.model.pieceSize
import com.woodimension.app.designsystem.shapes.DesignPolygons
import com.woodimension.app.designsystem.shapes.toPath
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/*
 * Where everything sits on a Creative Studio piece, shared by the customer app's live preview and Studio's
 * engraving files. Everything is laid out on a canvas of any size: the piece fills a fixed share of it.
 */

/**
 * The engraving fonts: one fixed open-licence font per style, bundled with this module (assets/fonts/engraving), the
 * same in the phone app, Studio, the watch and the website, so the letters are engraved exactly as they were shown.
 * Each is pinned to semi-bold, the weight engraving uses.
 */
object EngravingFonts {
    private val cache = java.util.concurrent.ConcurrentHashMap<EngravingFont, FontFamily>()

    fun file(font: EngravingFont): String = "fonts/engraving/" + when (font) {
        EngravingFont.Rounded -> "Rounded.ttf"
        EngravingFont.Classic -> "Classic.ttf"
        EngravingFont.Modern -> "Modern.ttf"
        EngravingFont.Typewriter -> "Typewriter.ttf"
        EngravingFont.Script -> "Script.ttf"
    }

    fun family(font: EngravingFont, assets: android.content.res.AssetManager): FontFamily = cache.getOrPut(font) {
        FontFamily(androidx.compose.ui.text.font.Font(file(font), assets, weight = androidx.compose.ui.text.font.FontWeight.SemiBold))
    }
}

/**
 * How engraving text is laid out, everywhere it's measured or drawn (the app's preview, its size advice, Studio's laser
 * files and the website): lines break greedily at spaces (a word too long for a line breaks between letters), with
 * no extra font padding. Simple on purpose, so a web browser lays the same text out the same way.
 */
object EngravingText {
    val LineBreaking: androidx.compose.ui.text.style.LineBreak = androidx.compose.ui.text.style.LineBreak.Simple
    val Platform: androidx.compose.ui.text.PlatformTextStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
}

/** This engraving font's family, loaded from the bundled fonts. */
@androidx.compose.runtime.Composable
fun EngravingFont.rememberFontFamily(): FontFamily {
    val assets = androidx.compose.ui.platform.LocalContext.current.applicationContext.assets
    return androidx.compose.runtime.remember(this) { EngravingFonts.family(this, assets) }
}

fun textCentreFraction(design: Design): Offset = layoutFor(design, Size(1000f, 1000f)).textCenter / 1000f

fun pieceFraction(category: ProductCategory): Float = when (category) {
    ProductCategory.Keychain -> 0.7f
    ProductCategory.Bookmark -> 0.84f
    else -> 0.8f
}

/** Where the piece, its hole, ring and text sit on a canvas. Lengths are in the canvas's units. */
class DesignLayout(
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

fun layoutFor(design: Design, size: Size): DesignLayout {
    val s = min(size.width, size.height)
    val keychain = design.category == ProductCategory.Keychain
    val bookmark = design.category == ProductCategory.Bookmark
    val tag = design.shape == DesignShape.Tag
    // The December 2026 products (name stands, ornaments, frames …): text spot and hole from ProductPieces.
    val spot = ProductPieces.textSpot(design.shape)
    val box = pieceFraction(design.category) * s
    val piece = design.pieceSize()
    val aspect = piece.widthMm / piece.heightMm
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
    var keychainTextSpace = Float.NaN
    // Keychain holes are real sizes: the same diameter and distance from the edge on every shape and size.
    val unitsPerMm = w / piece.widthMm
    val holeEdge = KeychainSizes.HOLE_EDGE_MM * unitsPerMm
    when {
        keychain && tag -> {
            holeRadius = KeychainSizes.HOLE_DIAMETER_MM / 2f * unitsPerMm
            hole = Offset(bounds.left + holeEdge, bounds.center.y)
            ringRadius = holeRadius * 2.4f
            ringCenter = Offset(hole.x - ringRadius * 0.8f, hole.y)
            // The text sits in the space right of the hole.
            textBase = Offset((hole.x + holeRadius + bounds.right) / 2f, bounds.center.y)
        }
        keychain -> {
            holeRadius = KeychainSizes.HOLE_DIAMETER_MM / 2f * unitsPerMm
            hole = if (design.shape == DesignShape.Heart) {
                Offset(bounds.left + w * 0.26f, bounds.top + holeEdge)
            } else {
                Offset(bounds.center.x, bounds.top + holeEdge)
            }
            ringRadius = holeRadius * 2.4f
            ringCenter = Offset(hole.x, hole.y - ringRadius * 0.8f)
            // The text sits in the space below the hole (above the heart's narrowing point).
            val margin = ProductSizeGuesses.EDGE_MARGIN_MM * unitsPerMm
            // The heart's hole is in its left lobe: its text starts just below the hole, above the narrowing point.
            val heart = design.shape == DesignShape.Heart
            val textTop = if (heart) maxOf(bounds.top + h * 0.3f, hole.y + holeRadius + margin * 0.5f) else maxOf(hole.y, bounds.top + holeEdge) + holeRadius + margin
            val textBottom = bounds.bottom - if (heart) h * 0.28f else margin * 1.6f
            textBase = Offset(bounds.center.x, (textTop + textBottom) / 2f)
            keychainTextSpace = textBottom - textTop
        }
        spot != null -> {
            ProductPieces.hole(design.shape)?.let { hp ->
                holeRadius = hp.diameterMm / 2f * unitsPerMm
                hole = Offset(bounds.left + hp.x * w, bounds.top + hp.y * h)
            }
            textBase = Offset(bounds.left + spot.cx * w, bounds.top + spot.cy * h)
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
        // As big as the spot allows, but small enough that the longest word fits on one line (a name never breaks).
        spot != null -> {
            val longestWord = design.text.ifBlank { "Your text" }.trim().split(Regex("\\s+")).maxOf { it.length }.coerceAtLeast(4)
            minOf(min(w, h) * spot.font, w * spot.maxWidth / (0.64f * longestWord))
        }
        bookmark -> w * 0.4f
        // Two lines must fit in the space below the hole.
        !keychainTextSpace.isNaN() -> minOf(min(w, h) * 0.19f, keychainTextSpace * 0.44f)
        else -> min(w, h) * 0.19f
    }
    val maxTextWidth = when {
        spot != null -> w * spot.maxWidth
        tag && hole != null -> (bounds.right - (hole.x + holeRadius)) - 2f * ProductSizeGuesses.EDGE_MARGIN_MM * unitsPerMm
        bookmark -> h * 0.66f
        keychain && design.shape == DesignShape.Heart -> w * 0.62f
        keychain && design.shape == DesignShape.Shield -> w * 0.74f
        keychain && design.shape == DesignShape.Hexagon -> w * 0.72f
        else -> w * 0.8f
    }
    return DesignLayout(bounds, hole, holeRadius, ringCenter, ringRadius, textCenter, fontPx, maxTextWidth, rotateText = bookmark)
}

/**
 * Where the customer's photo sits on the front (null without one): centred where the text starts out, as wide as the
 * text may run and as tall as the piece allows, times the photo size. The photo is cropped to fill it.
 */
fun photoBox(design: Design, layout: DesignLayout): Rect? {
    if (!design.hasPhoto) return null
    val b = layout.bounds
    val cx = layout.textCenter.x - design.textOffsetX * b.width
    val cy = layout.textCenter.y - design.textOffsetY * b.height
    val maxH = 2f * min(cy - b.top, b.bottom - cy) * 0.88f
    val f = design.photoSize.fraction
    val w = layout.maxTextWidth * f
    val h = min(b.height * 0.8f, maxH) * f
    return Rect(cx - w / 2f, cy - h / 2f, cx + w / 2f, cy + h / 2f)
}

/** The shape (width / height) of the front photo's space, or null without a photo. */
fun photoSpaceAspect(design: Design): Float? =
    photoBox(design, layoutFor(design, Size(1000f, 1000f)))?.let { if (it.height > 0f) it.width / it.height else null }

/** The shape (width / height) of the space opposite the logo on a personalised keychain back, or null. */
fun backPhotoSpaceAspect(design: Design): Float? =
    backLayout(design)?.content?.let { if (it.height > 0f) it.width / it.height else null }

/** This design's outline inside [bounds]: a keychain's Rounded Tag gets its size's real corner radius. */
fun Design.outline(bounds: Rect): Path {
    if (category == ProductCategory.Keychain && shape == DesignShape.Tag) {
        val radius = KeychainSizes.box(size).cornerRadiusMm * bounds.width / pieceSize().widthMm
        return Path().apply { addRoundRect(RoundRect(bounds, CornerRadius(radius))) }
    }
    return shape.outline(bounds)
}

/**
 * Stretches a shape so its actual edges touch [bounds]. Polygons are drawn to fit a circle, so a hexagon or flower
 * otherwise stops short of its box (its rounded points never reach it), making the real piece smaller than its size.
 */
internal fun Path.fillTo(bounds: Rect): Path {
    // The drawn edge's real extent (walking along it), not the curves' control points, which lie further out.
    var minX = Float.MAX_VALUE; var minY = Float.MAX_VALUE; var maxX = -Float.MAX_VALUE; var maxY = -Float.MAX_VALUE
    val measure = android.graphics.PathMeasure(asAndroidPath(), true)
    val pos = FloatArray(2)
    do {
        val length = measure.length
        val steps = 400
        for (i in 0..steps) {
            measure.getPosTan(length * i / steps, pos, null)
            minX = minOf(minX, pos[0]); maxX = maxOf(maxX, pos[0]); minY = minOf(minY, pos[1]); maxY = maxOf(maxY, pos[1])
        }
    } while (measure.nextContour())
    val from = Rect(minX, minY, maxX, maxY)
    if (from.width <= 0f || from.height <= 0f) return this
    val m = android.graphics.Matrix().apply {
        setRectToRect(
            android.graphics.RectF(from.left, from.top, from.right, from.bottom),
            android.graphics.RectF(bounds.left, bounds.top, bounds.right, bounds.bottom),
            android.graphics.Matrix.ScaleToFit.FILL,
        )
    }
    asAndroidPath().transform(m)
    return this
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
        DesignShape.Hexagon -> DesignPolygons.Hexagon.toPath(bounds).fillTo(bounds)
        DesignShape.Flower -> DesignPolygons.Flower.toPath(bounds).fillTo(bounds)
        DesignShape.Square -> DesignPolygons.Squircle.toPath(bounds)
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
        else -> ProductPieces.outline(this, bounds) ?: Path().apply { addRect(bounds) }
    }
}

fun starPath(center: Offset, radius: Float): Path {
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

/** One part of a decorative pattern: a filled shape, or a line drawn [width] wide (dashed when [dash] is set). */
sealed interface PatternMark {
    val path: Path
    /** [circle] is set for round dots: centre x, centre y and radius (so they can be described simply). */
    data class Fill(override val path: Path, val circle: FloatArray? = null) : PatternMark
    data class Line(override val path: Path, val width: Float, val dash: FloatArray? = null, val round: Boolean = false) : PatternMark
}

/**
 * The design's decorative pattern as shapes and lines, laid out with [layout]. [minStroke] is the thinnest a line may
 * be (one screen dp in the preview; nothing for the laser file).
 */
fun patternMarks(design: Design, layout: DesignLayout, minStroke: Float = 0f): List<PatternMark> {
    val b = layout.bounds
    val m = min(b.width, b.height)
    val stroke = max(minStroke, m * 0.012f)
    val marks = mutableListOf<PatternMark>()
    // Engraving that comes with the shape itself (the controller's d-pad and buttons).
    ProductPieces.motif(design.shape, b).forEach { marks += PatternMark.Fill(it) }
    // Where whole stars and dots may go: on the wood, not over the hole (nothing is cut off at the edge).
    val wood = design.outline(b).let { outline ->
        layout.hole?.let { h -> Path.combine(PathOperation.Difference, outline, Path().apply { addOval(Rect(h, layout.holeRadius * 1.6f)) }) } ?: outline
    }
    fun fitsWhole(centre: Offset, radius: Float): Boolean {
        val disc = Path().apply { addOval(Rect(centre, radius * 1.15f)) }
        return Path.combine(PathOperation.Difference, disc, wood).isEmpty
    }
    when (design.pattern) {
        DecorativePattern.None -> Unit
        DecorativePattern.Border -> {
            val inset = m * 0.08f
            val inner = Rect(b.left + inset, b.top + inset, b.right - inset, b.bottom - inset)
            marks += PatternMark.Line(design.outline(inner), stroke, dash = floatArrayOf(m * 0.05f, m * 0.03f))
        }
        DecorativePattern.Dots -> {
            val gap = m * 0.1f
            var y = b.top + gap / 2
            while (y < b.bottom) {
                var x = b.left + gap / 2
                while (x < b.right) {
                    if ((Offset(x, y) - layout.textCenter).getDistance() > m * 0.24f && fitsWhole(Offset(x, y), m * 0.013f)) {
                        marks += PatternMark.Fill(Path().apply { addOval(Rect(Offset(x, y), m * 0.013f)) }, floatArrayOf(x, y, m * 0.013f))
                    }
                    x += gap
                }
                y += gap
            }
        }
        DecorativePattern.Stars -> {
            // As many stars as before (the first 16 tries that miss the text), but only whole ones: a star that
            // would be cut off by the edge or the hole is skipped and the next try takes its place.
            // The random numbers are read in the same order as before, so whole stars stay exactly where they were.
            val random = Random(design.shape.ordinal + 99)
            val clearOfText = { p: Offset -> (p - layout.textCenter).getDistance() > m * 0.26f }
            var wanted = 0
            var placed = 0
            for (attempt in 0 until 60) {
                val p = Offset(b.left + random.nextFloat() * b.width, b.top + random.nextFloat() * b.height)
                if (!clearOfText(p)) continue
                val radius = m * (0.03f + random.nextFloat() * 0.025f)
                if (attempt < 16) wanted++
                if (attempt >= 16 && placed >= wanted) break
                if (fitsWhole(p, radius) && placed < maxOf(wanted, 1)) {
                    marks += PatternMark.Fill(starPath(p, radius))
                    placed++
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
                val step = b.width / 120f
                while (x <= b.right) {
                    path.lineTo(x, y0 + sin((x - b.left) / b.width * 4f * PI.toFloat()) * m * 0.025f)
                    x += step
                }
                marks += PatternMark.Line(path, stroke, round = true)
            }
        }
        DecorativePattern.Leaves -> {
            val vineY = b.bottom - b.height * 0.2f
            val vine = Path()
            var x = b.left
            vine.moveTo(x, vineY)
            val step = b.width / 120f
            while (x <= b.right) {
                vine.lineTo(x, vineY + sin((x - b.left) / b.width * 3f * PI.toFloat()) * m * 0.03f)
                x += step
            }
            marks += PatternMark.Line(vine, stroke, round = true)
            val leafCount = 7
            for (i in 0 until leafCount) {
                val lx = b.left + b.width * (i + 0.5f) / leafCount
                val ly = vineY + sin((lx - b.left) / b.width * 3f * PI.toFloat()) * m * 0.03f
                val up = i % 2 == 0
                val leafW = m * 0.1f
                val leafH = m * 0.045f
                val leaf = Path().apply { addOval(Rect(Offset(lx, if (up) ly - leafH else ly), Size(leafW, leafH))) }
                leaf.transform(Matrix().apply { translate(lx, ly); rotateZ(if (up) -35f else 35f); translate(-lx, -ly) })
                marks += PatternMark.Fill(leaf)
            }
        }
    }
    return marks
}
