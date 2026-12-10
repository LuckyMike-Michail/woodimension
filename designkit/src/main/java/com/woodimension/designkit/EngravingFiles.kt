package com.woodimension.designkit

import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathIterator
import androidx.compose.ui.graphics.PathSegment
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import com.woodimension.app.data.model.Design
import com.woodimension.app.data.model.pieceSize
import com.woodimension.app.ui.studio.PatternMark
import com.woodimension.app.ui.studio.ProductPieces
import com.woodimension.app.ui.studio.layoutFor
import com.woodimension.app.ui.studio.outline
import com.woodimension.app.ui.studio.patternMarks
import java.io.OutputStream
import java.util.Locale
import kotlin.math.max

/**
 * A design ready for the laser, at real size in millimetres, laid out exactly as the customer's preview: the same
 * outline, hole, pattern and text (same font, size, line breaks and position). [cut] is what the laser cuts through
 * (the outline and the hole); [engrave] is what it engraves (text, already turned into shapes, and the pattern),
 * every part a filled shape.
 */
class EngravingArt(
    val widthMm: Float,
    val heightMm: Float,
    val cut: List<Path>,
    val engrave: List<Path>,
    /**
     * Keychains: the back (the logo badge, or a personalised back), as seen after flipping the piece over left to
     * right. Every shape is the same both ways round, so it lines up with the cut outline after flipping.
     */
    val back: List<Path> = emptyList(),
    /** Keychains: the piece's outline and hole as seen turned over (hole on the other side), to line the back up. */
    val backGuide: List<Path> = emptyList(),
    /**
     * The other pieces cut with this one (a name stand's base, a phone stand's kickstand, wall art's layers …), already
     * placed beside it on the sheet. Empty for one-piece products.
     */
    val parts: List<SheetPart> = emptyList(),
    /** How far tabs stick out under the engraved piece (standing pieces), in mm. */
    val tabMm: Float = 0f,
    /**
     * Where the customer's photo goes on the front (a box, not cut or engraved): the customer sends the photo by
     * email, and staff check it, then place it here in LightBurn. Empty without a photo.
     */
    val photoGuide: List<Path> = emptyList(),
    /** The same for a photo on a keychain's personalised back, as seen turned over. */
    val backPhotoGuide: List<Path> = emptyList(),
) {
    /** The whole sheet: the engraved piece (top left) and its other parts. */
    val sheetWidthMm: Float get() = maxOf(widthMm, parts.maxOfOrNull { it.x + it.widthMm } ?: 0f)
    val sheetHeightMm: Float get() = maxOf(heightMm + tabMm, parts.maxOfOrNull { it.y + it.heightMm } ?: 0f)
}

/** One extra piece on the sheet: its cut lines (already moved to [x], [y]) and what it is. */
class SheetPart(val name: String, val cut: List<Path>, val x: Float, val y: Float, val widthMm: Float, val heightMm: Float)

object EngravingFiles {
    /** The layout canvas: any size works, everything scales with it. */
    private const val CANVAS = 1000f

    /**
     * Builds the laser art for [design]. [fontFamily] is the engraving font as the customer app resolves it
     * (EngravingFont.toFontFamily); [resolver] turns it into the real typeface for the letter shapes.
     */
    fun art(
        design: Design,
        measurer: TextMeasurer,
        fontFamily: FontFamily,
        resolver: FontFamily.Resolver,
        /** The back's text font, when it differs from the front's. */
        backFontFamily: FontFamily = fontFamily,
    ): EngravingArt {
        val layout = layoutFor(design, Size(CANVAS, CANVAS))
        val bounds = layout.bounds
        val size = design.pieceSize()
        val mmPerUnit = size.widthMm / bounds.width
        // From the layout canvas to millimetres, with the piece's top-left corner at 0, 0.
        val toMm = Matrix().apply {
            setTranslate(-bounds.left, -bounds.top)
            postScale(mmPerUnit, mmPerUnit)
        }
        fun mm(path: Path): Path = Path(path).apply { transform(toMm) }

        val outline = design.outline(bounds).asAndroidPath()
        val hole = layout.hole?.let { centre ->
            Path().apply { addCircle(centre.x, centre.y, layout.holeRadius, Path.Direction.CW) }
        }
        // Like the preview: engraving only inside the outline, and never across the hole.
        val area = Path(outline).apply { if (hole != null) op(hole, Path.Op.DIFFERENCE) }
        fun clipped(path: Path): Path = Path(path).apply { op(area, Path.Op.INTERSECT) }

        val engrave = mutableListOf<Path>()
        patternMarks(design, layout).forEach { mark ->
            val shape = when (mark) {
                is PatternMark.Fill -> mark.path.asAndroidPath()
                is PatternMark.Line -> Path().also { out ->
                    // A line becomes the filled shape of the stroke (dashes included), so the laser engraves its width.
                    Paint().apply {
                        style = Paint.Style.STROKE
                        strokeWidth = mark.width
                        strokeCap = if (mark.round) Paint.Cap.ROUND else Paint.Cap.BUTT
                        strokeJoin = Paint.Join.ROUND
                        pathEffect = mark.dash?.let { DashPathEffect(it, 0f) }
                    }.getFillPath(mark.path.asAndroidPath(), out)
                }
            }
            engrave += mm(clipped(shape))
        }
        textShape(design, layout.fontPx, layout.maxTextWidth, layout.textCenter, layout.rotateText, measurer, fontFamily, resolver)
            ?.let { engrave += mm(clipped(it)) }

        // Standing pieces get tabs under their bottom edge, to push into their base.
        val tabs = ProductPieces.tabs(design.shape)
        val outlineMm = if (tabs.isEmpty()) mm(outline) else ProductPieces.withTabs(design.shape, mm(outline).asComposePath(), size.widthMm, size.heightMm).asAndroidPath()
        val cut = listOfNotNull(outlineMm, hole?.let { mm(it) })
        val tabMm = if (tabs.isEmpty()) 0f else ProductPieces.THICKNESS_MM
        val parts = placeParts(size.widthMm, size.heightMm + tabMm, ProductPieces.extraParts(design.shape, size.widthMm, size.heightMm))
        val backGuide = com.woodimension.app.ui.studio.backLayout(design)?.let { g ->
            listOfNotNull(g.outline, g.hole?.let { h -> Path().apply { addCircle(h.cx, h.cy, h.r, Path.Direction.CW) } })
        }.orEmpty()
        val photoGuide = com.woodimension.app.ui.studio.photoBox(design, layout)?.let { r ->
            listOf(mm(Path().apply { addRect(r.left, r.top, r.right, r.bottom, Path.Direction.CW) }))
        }.orEmpty()
        val backPhotoGuide = if (!design.hasBackPhoto) emptyList() else com.woodimension.app.ui.studio.backLayout(design)?.content?.let { r ->
            listOf(Path().apply { addRect(r.left, r.top, r.right, r.bottom, Path.Direction.CW) })
        }.orEmpty()
        return EngravingArt(
            size.widthMm, size.heightMm, cut, engrave.filterNot { it.isEmpty }, backArt(design, measurer, backFontFamily, resolver), backGuide, parts, tabMm,
            photoGuide, backPhotoGuide,
        )
    }

    /** "the customer's photo goes here" note for a guide box, with its size in mm. */
    private fun photoNote(guide: Path): String {
        val r = android.graphics.RectF().also { guide.computeBounds(it, true) }
        return "Customer's photo goes here: ${dim(r.width())} × ${dim(r.height())} mm. The customer emails it, already cropped to this shape: scale it to fill the box. Check it is appropriate before engraving."
    }

    private fun StringBuilder.photoGroup(guides: List<Path>) {
        if (guides.isEmpty()) return
        append("""  <g id="photo" fill="none" stroke="$GUIDE_COLOUR" stroke-width="0.1">""").append('\n')
        append("    <title>").append(escape(photoNote(guides.first()))).append("</title>\n")
        guides.forEach { append("""    <path d="""").append(pathData(it)).append("\"/>\n") }
        append("  </g>\n")
    }

    /** The widest a row of parts gets before the next row starts, in mm (fits most school and hobby laser beds). */
    const val SHEET_ROW_MM = 480f
    private const val PART_GAP_MM = 4f

    /** Lays the extra parts out in rows beside and below the engraved piece ([mainW] × [mainH]), [PART_GAP_MM] apart. */
    private fun placeParts(mainW: Float, mainH: Float, parts: List<ProductPieces.Part>): List<SheetPart> {
        val placed = mutableListOf<SheetPart>()
        var x = mainW + PART_GAP_MM
        var y = 0f
        var rowH = mainH
        val rowMax = maxOf(SHEET_ROW_MM, mainW)
        parts.forEach { part ->
            if (x + part.widthMm > rowMax && x > 0f) {
                y += rowH + PART_GAP_MM
                x = 0f
                rowH = 0f
            }
            val move = Matrix().apply { setTranslate(x, y) }
            placed += SheetPart(part.name, part.cut.map { Path(it.asAndroidPath()).apply { transform(move) } }, x, y, part.widthMm, part.heightMm)
            x += part.widthMm + PART_GAP_MM
            rowH = maxOf(rowH, part.heightMm)
        }
        return placed
    }

    /** The back's engraving in millimetres (as seen after flipping the piece left to right), clipped to the piece. */
    fun backArt(design: Design, measurer: TextMeasurer, fontFamily: FontFamily, resolver: FontFamily.Resolver): List<Path> {
        val back = com.woodimension.app.ui.studio.backLayout(design) ?: return emptyList()
        val area = Path(back.outline).apply {
            back.hole?.let { h -> op(Path().apply { addCircle(h.cx, h.cy, h.r, Path.Direction.CW) }, Path.Op.DIFFERENCE) }
        }
        val parts = mutableListOf<Path>()
        parts += com.woodimension.app.ui.studio.logoShapes(back.logo)
        back.divider?.let { parts += com.woodimension.app.ui.studio.dividerShape(it) }
        back.content?.takeIf { it.width > 3f && it.height > 3f }?.let { box ->
            when (design.backContent) {
                com.woodimension.app.data.model.BackContent.Picture -> parts += com.woodimension.app.ui.studio.pictureShape(design.backPicture, box)
                com.woodimension.app.data.model.BackContent.Text -> {
                    // Always one line, as big as fits the space; the chosen text size makes it smaller, never bigger.
                    val text = design.backText.trim()
                    if (text.isNotEmpty()) {
                        val typeface = resolver.resolve(fontFamily, FontWeight.SemiBold).value as? Typeface ?: Typeface.DEFAULT
                        val paint = Paint().apply { this.typeface = typeface; textSize = 100f; isAntiAlias = true }
                        val wide = paint.measureText(text).coerceAtLeast(1f)
                        val size = minOf(box.height * 0.62f, 100f * box.width * 0.96f / wide) * minOf(1f, design.backTextSize.scale)
                        // Drawn 20 times larger, then scaled down: at a few units tall Android rounds the letter
                        // spacing to whole units and the letters run together.
                        val up = 20f
                        paint.textSize = size * up
                        val fm = paint.fontMetrics
                        val line = Path()
                        paint.getTextPath(text, 0, text.length, box.center.x * up - paint.measureText(text) / 2f, box.center.y * up - (fm.ascent + fm.descent) / 2f, line)
                        line.transform(Matrix().apply { setScale(1f / up, 1f / up) })
                        parts += line
                    }
                }
                // The customer's photo isn't here (it never comes through the app): the back file shows a guide box.
                com.woodimension.app.data.model.BackContent.Photo -> Unit
            }
        }
        return parts.map { Path(it).apply { op(area, Path.Op.INTERSECT) } }.filterNot { it.isEmpty }
    }

    /** The engraved text as letter shapes, laid out exactly as the preview lays it out. Null when there's no text. */
    private fun textShape(
        design: Design,
        fontPx: Float,
        maxWidth: Float,
        centre: Offset,
        rotate: Boolean,
        measurer: TextMeasurer,
        fontFamily: FontFamily,
        resolver: FontFamily.Resolver,
    ): Path? {
        val text = design.text.trim()
        if (text.isEmpty()) return null
        val sizePx = fontPx * design.textSize.scale
        // Density 1: a font size in sp is then the same number of canvas units.
        val result = measurer.measure(
            text = design.text,
            style = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.SemiBold, fontSize = sizePx.sp, textAlign = TextAlign.Center, lineBreak = com.woodimension.app.ui.studio.EngravingText.LineBreaking, platformStyle = com.woodimension.app.ui.studio.EngravingText.Platform),
            overflow = TextOverflow.Ellipsis,
            maxLines = 2,
            constraints = Constraints(maxWidth = max(1, maxWidth.toInt())),
            density = Density(1f),
        )
        val typeface = resolver.resolve(fontFamily, FontWeight.SemiBold).value as? Typeface ?: Typeface.DEFAULT
        val paint = Paint().apply {
            this.typeface = typeface
            textSize = sizePx
            isAntiAlias = true
        }
        val left = centre.x - result.size.width / 2f
        val top = centre.y - result.size.height / 2f
        val shape = Path()
        for (line in 0 until result.lineCount) {
            val start = result.getLineStart(line)
            val end = result.getLineEnd(line, visibleEnd = true)
            var chunk = design.text.substring(start, end).trimEnd()
            if (result.isLineEllipsized(line)) chunk += "…"
            if (chunk.isEmpty()) continue
            val linePath = Path()
            paint.getTextPath(chunk, 0, chunk.length, left + result.getLineLeft(line), top + result.getLineBaseline(line), linePath)
            shape.addPath(linePath)
        }
        if (rotate) shape.transform(Matrix().apply { setRotate(-90f, centre.x, centre.y) })
        return shape
    }

    // ---------------------------------------------------------------------------------------------------------------
    // SVG for LightBurn

    /** LightBurn puts each colour on its own layer: red for cutting, black for engraving. */
    const val CUT_COLOUR = "#FF0000"
    const val ENGRAVE_COLOUR = "#000000"
    /** The back file's guide outline (not cut): green, its own LightBurn layer. */
    const val GUIDE_COLOUR = "#00B000"

    /** The front as an SVG at real size (millimetres): a red cut layer and a black engrave layer. */
    fun svg(art: EngravingArt, title: String): String = buildString {
        val w = num(art.sheetWidthMm)
        val h = num(art.sheetHeightMm)
        append("""<?xml version="1.0" encoding="UTF-8"?>""").append('\n')
        append("""<svg xmlns="http://www.w3.org/2000/svg" width="${w}mm" height="${h}mm" viewBox="0 0 $w $h">""").append('\n')
        append("  <title>").append(escape(title)).append("</title>\n")
        append("""  <g id="engrave" fill="$ENGRAVE_COLOUR" stroke="none" fill-rule="nonzero">""").append('\n')
        art.engrave.forEach { append("""    <path d="""").append(pathData(it)).append("\"/>\n") }
        append("  </g>\n")
        append("""  <g id="cut" fill="none" stroke="$CUT_COLOUR" stroke-width="0.1">""").append('\n')
        art.cut.forEach { append("""    <path d="""").append(pathData(it)).append("\"/>\n") }
        art.parts.forEachIndexed { i, part ->
            append("""    <g id="part-${i + 1}">""").append('\n')
            append("      <title>").append(escape(part.name)).append("</title>\n")
            part.cut.forEach { append("""      <path d="""").append(pathData(it)).append("\"/>\n") }
            append("    </g>\n")
        }
        append("  </g>\n")
        photoGroup(art.photoGuide)
        append("</svg>\n")
    }

    /**
     * The back of a keychain as its own SVG, at the same real size: a green guide outline of the piece turned over
     * (left to right, so the hole is on the other side) and the back's engraving in black. Cut and engrave the front
     * from [svg], flip the piece over in the same place, then engrave this one. The guide isn't for cutting: switch
     * its output off in LightBurn, or use it to line the piece up. Null for pieces without a back.
     */
    fun backSvg(art: EngravingArt, title: String): String? {
        if (art.back.isEmpty()) return null
        return buildString {
            val w = num(art.widthMm)
            val h = num(art.heightMm)
            append("""<?xml version="1.0" encoding="UTF-8"?>""").append('\n')
            append("""<svg xmlns="http://www.w3.org/2000/svg" width="${w}mm" height="${h}mm" viewBox="0 0 $w $h">""").append('\n')
            append("  <title>").append(escape(title)).append("</title>\n")
            append("""  <g id="engrave" fill="$ENGRAVE_COLOUR" stroke="none" fill-rule="nonzero">""").append('\n')
            art.back.forEach { append("""    <path d="""").append(pathData(it)).append("\"/>\n") }
            append("  </g>\n")
            append("""  <g id="guide" fill="none" stroke="$GUIDE_COLOUR" stroke-width="0.1">""").append('\n')
            art.backGuide.forEach { append("""    <path d="""").append(pathData(it)).append("\"/>\n") }
            append("  </g>\n")
            photoGroup(art.backPhotoGuide)
            append("</svg>\n")
        }
    }

    /**
     * An Android path as SVG path data. Curves are written as cubic Béziers, the form laser software reads most
     * reliably: a rounded corner (a conic, as Android stores it) becomes one smooth cubic, not dozens of tiny pieces.
     */
    fun pathData(path: Path): String = buildString {
        val iterator = path.asComposePath().iterator(PathIterator.ConicEvaluation.AsConic, 0.01f)
        val p = FloatArray(8)
        while (iterator.hasNext()) {
            val seg: PathSegment = iterator.next()
            val pts = seg.points
            for (i in pts.indices) p[i] = pts[i]
            when (seg.type) {
                PathSegment.Type.Move -> append('M').append(num(p[0])).append(' ').append(num(p[1]))
                PathSegment.Type.Line -> append('L').append(num(p[2])).append(' ').append(num(p[3]))
                PathSegment.Type.Quadratic -> {
                    // A quadratic is exactly a cubic with its controls two thirds of the way to the quadratic's.
                    val c1x = p[0] + 2f / 3f * (p[2] - p[0]); val c1y = p[1] + 2f / 3f * (p[3] - p[1])
                    val c2x = p[4] + 2f / 3f * (p[2] - p[4]); val c2y = p[5] + 2f / 3f * (p[3] - p[5])
                    cubic(c1x, c1y, c2x, c2y, p[4], p[5])
                }
                PathSegment.Type.Conic -> {
                    // A conic (a circular arc, for rounded corners and holes) as one cubic: the standard
                    // approximation, within 0.03 % of the true arc for a quarter circle.
                    val w = seg.weight
                    val k = 4f * w / (3f * (1f + w))
                    cubic(p[0] + k * (p[2] - p[0]), p[1] + k * (p[3] - p[1]), p[4] + k * (p[2] - p[4]), p[5] + k * (p[3] - p[5]), p[4], p[5])
                }
                PathSegment.Type.Cubic -> cubic(p[2], p[3], p[4], p[5], p[6], p[7])
                PathSegment.Type.Close -> append('Z')
                else -> Unit
            }
        }
    }

    private fun StringBuilder.cubic(x1: Float, y1: Float, x2: Float, y2: Float, x: Float, y: Float) {
        append('C').append(num(x1)).append(' ').append(num(y1)).append(' ').append(num(x2)).append(' ').append(num(y2))
            .append(' ').append(num(x)).append(' ').append(num(y))
    }

    private fun num(v: Float): String = String.format(Locale.ROOT, "%.3f", v).trimEnd('0').trimEnd('.').ifEmpty { "0" }

    private fun escape(s: String): String = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

    // ---------------------------------------------------------------------------------------------------------------
    // PDF job sheet

    /** What the job sheet says about the order, besides the design itself. */
    data class JobInfo(
        val reference: String,
        val title: String,
        val details: List<Pair<String, String>>,
        val instructions: String,
        val footer: String,
    )

    private const val PT_PER_MM = 72f / 25.4f

    /** An A4 job sheet: the reference, the art at real size (cut in red, engrave in black), the details and instructions. */
    fun jobSheetPdf(art: EngravingArt, info: JobInfo, out: OutputStream) {
        val pageW = 595
        val pageH = 842
        val document = PdfDocument()
        val page = document.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, 1).create())
        val c = page.canvas
        val margin = 15f * PT_PER_MM
        val ink = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.BLACK }
        val grey = TextPaint(ink).apply { color = android.graphics.Color.rgb(90, 90, 90) }

        // Header.
        var y = margin + 10f
        c.drawText("Woodimension job sheet", margin, y, TextPaint(ink).apply { textSize = 11f })
        y += 26f
        c.drawText(info.reference, margin, y, TextPaint(ink).apply { textSize = 22f; typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD) })
        y += 20f
        c.drawText(info.title, margin, y, TextPaint(ink).apply { textSize = 14f; typeface = Typeface.DEFAULT_BOLD })
        y += 18f

        // The art at real size (scaled down only if it can't fit, and then it says so).
        val boxW = pageW - margin * 2
        val boxH = 165f * PT_PER_MM
        val realW = art.sheetWidthMm * PT_PER_MM
        val realH = art.sheetHeightMm * PT_PER_MM
        val fit = minOf(1f, boxW / realW, boxH / realH)
        val drawW = realW * fit
        val drawH = realH * fit
        // Tall, narrow pieces (bookmarks): the drawing on the left and the details beside it, so everything fits.
        val beside = drawW < boxW * 0.4f && drawH > drawW * 1.6f
        val ox = if (beside) margin else margin + (boxW - drawW) / 2f
        val oy = y + 8f
        c.save()
        c.translate(ox, oy)
        c.scale(PT_PER_MM * fit, PT_PER_MM * fit)
        val engravePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.BLACK; style = Paint.Style.FILL }
        val cutPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.RED; style = Paint.Style.STROKE; strokeWidth = 0.25f }
        art.engrave.forEach { c.drawPath(it, engravePaint) }
        art.cut.forEach { c.drawPath(it, cutPaint) }
        art.parts.forEach { part -> part.cut.forEach { c.drawPath(it, cutPaint) } }
        val guidePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(0, 160, 0); style = Paint.Style.STROKE; strokeWidth = 0.35f; pathEffect = DashPathEffect(floatArrayOf(1.5f, 1f), 0f)
        }
        art.photoGuide.forEach { c.drawPath(it, guidePaint) }
        c.restore()
        val note = (if (fit < 1f) "Shown at ${(fit * 100).toInt()}% of real size. " else "Shown at real size. ") +
            "${dim(art.widthMm)} × ${dim(art.heightMm)} mm. Red: cut. Black: engrave." +
            (if (art.parts.isEmpty()) "" else " Also cut (in the same file): " + art.parts.joinToString("; ") { it.name } + ".") +
            (if (art.photoGuide.isEmpty()) "" else " Green box: " + photoNote(art.photoGuide.first())) +
            (if (art.backPhotoGuide.isEmpty()) "" else " Back: a photo too (green box in the back file).")
        // Where the details go, and how wide they may be.
        val left: Float
        val width: Float
        if (beside) {
            left = margin + drawW + 24f
            width = boxW - drawW - 24f
            y = oy
            y += drawWrapped(c, note, left, y, width, TextPaint(grey).apply { textSize = 9f }) + 14f
        } else {
            left = margin
            width = boxW
            y = oy + drawH + 8f
            // Wrapped: with extra parts or a photo the note runs to several lines.
            y += drawWrapped(c, note, margin, y, boxW, TextPaint(grey).apply { textSize = 9f }) + 14f
        }

        // Details, two columns.
        val labelPaint = TextPaint(grey).apply { textSize = 10f }
        val valuePaint = TextPaint(ink).apply { textSize = 11f }
        info.details.forEach { (label, value) ->
            // Label and value share a row; a long value wraps and pushes the next row down.
            c.drawText(label, left, y + 10f, labelPaint)
            y += max(drawWrapped(c, value, left + 100f, y, width - 100f, valuePaint), 14f) + 6f
        }
        if (info.instructions.isNotBlank()) {
            y += 8f
            c.drawText("Customer's instructions", left, y + 10f, TextPaint(ink).apply { textSize = 11f; typeface = Typeface.DEFAULT_BOLD })
            y += 18f
            y += drawWrapped(c, info.instructions, left, y, width, valuePaint)
        }
        c.drawText(info.footer, margin, pageH - margin, TextPaint(grey).apply { textSize = 8f })
        document.finishPage(page)
        document.writeTo(out)
        document.close()
    }

    /** Draws wrapped text with its top at [top]; returns its height. */
    private fun drawWrapped(c: Canvas, text: String, left: Float, top: Float, width: Float, paint: TextPaint): Float {
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width.toInt().coerceAtLeast(1))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setMaxLines(12)
            .setEllipsize(android.text.TextUtils.TruncateAt.END)
            .build()
        c.save()
        c.translate(left, top)
        layout.draw(c)
        c.restore()
        return layout.height.toFloat()
    }

    private fun dim(mm: Float): String = if (mm >= 100f) String.format(Locale.ROOT, "%.0f", mm) else String.format(Locale.ROOT, "%.1f", mm)
}
