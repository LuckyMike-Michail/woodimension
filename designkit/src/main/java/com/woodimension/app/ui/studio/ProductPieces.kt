package com.woodimension.app.ui.studio

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.star
import com.woodimension.app.data.model.DesignShape
import com.woodimension.app.designsystem.shapes.toPath
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/*
 * The products added to Creative Studio in December 2026: name stands, gaming desk decorations, layered wall art,
 * Christmas ornaments, phone stands, mini signs, photo frames and desk organisers.
 *
 * PLACEHOLDER sizes: every millimetre here is a first guess, made so the laser files work for a test cut. Change a
 * number here and the app's preview, Studio's laser files and the job sheet all follow. All pieces are 3 mm birch.
 */
object ProductPieces {
    /** Birch sheet thickness for these products. Tabs are this tall, and slots this wide. */
    const val THICKNESS_MM = 3f

    /**
     * Width of a slot a 3 mm piece slots into. The laser's kerf (about 0.1–0.2 mm) widens it a little, which gives a
     * snug push fit in 3 mm birch. Make it 2.9 for a tighter fit or 3.1 for a looser one.
     */
    const val SLOT_MM = 3f

    /** The longest side of the main (engraved) piece, in millimetres. Null for the older shapes (see ProductSizeGuesses). */
    fun longestSideMm(shape: DesignShape): Float? = when (shape) {
        DesignShape.Plaque -> 160f
        DesignShape.ArchPlaque -> 156f
        DesignShape.Controller -> 120f
        DesignShape.PixelHeart -> 100f
        DesignShape.Mountains, DesignShape.Skyline -> 200f
        DesignShape.Bauble -> 85f
        DesignShape.Star -> 80f
        DesignShape.Tree -> 85f
        DesignShape.PhonePanel -> 130f
        DesignShape.HangingSign, DesignShape.StandingSign -> 120f
        DesignShape.FrameLandscape, DesignShape.FramePortrait -> 200f
        DesignShape.Organiser -> 160f
        else -> null
    }

    /** Where the text sits ([cx], [cy] as fractions of the piece), how big ([font] × the piece's shorter side) and how wide it may run. */
    data class TextSpot(val cx: Float, val cy: Float, val font: Float, val maxWidth: Float)

    fun textSpot(shape: DesignShape): TextSpot? = when (shape) {
        DesignShape.Plaque -> TextSpot(0.5f, 0.5f, 0.42f, 0.88f)
        DesignShape.ArchPlaque -> TextSpot(0.5f, 0.58f, 0.38f, 0.84f)
        DesignShape.Controller -> TextSpot(0.5f, 0.25f, 0.15f, 0.38f)
        DesignShape.PixelHeart -> TextSpot(0.5f, 0.4f, 0.17f, 0.72f)
        DesignShape.Mountains, DesignShape.Skyline -> TextSpot(0.5f, 0.24f, 0.12f, 0.72f)
        DesignShape.Bauble -> TextSpot(0.5f, 0.58f, 0.2f, 0.72f)
        DesignShape.Star -> TextSpot(0.5f, 0.56f, 0.14f, 0.46f)
        DesignShape.Tree -> TextSpot(0.5f, 0.68f, 0.14f, 0.56f)
        DesignShape.PhonePanel -> TextSpot(0.5f, 0.13f, 0.15f, 0.82f)
        DesignShape.HangingSign -> TextSpot(0.5f, 0.57f, 0.3f, 0.86f)
        DesignShape.StandingSign -> TextSpot(0.5f, 0.5f, 0.32f, 0.86f)
        DesignShape.FrameLandscape -> TextSpot(0.5f, 0.864f, 0.1f, 0.8f)
        DesignShape.FramePortrait -> TextSpot(0.5f, 0.905f, 0.09f, 0.8f)
        DesignShape.Organiser -> TextSpot(0.5f, 0.5f, 0.3f, 0.86f)
        else -> null
    }

    /** A hanging hole: its centre (fractions of the piece) and diameter in mm. */
    data class Hole(val x: Float, val y: Float, val diameterMm: Float)

    fun hole(shape: DesignShape): Hole? = when (shape) {
        DesignShape.Bauble -> Hole(0.5f, 0.075f, 4f)
        DesignShape.Star -> Hole(0.5f, 0.17f, 4f)
        DesignShape.Tree -> Hole(0.5f, 0.12f, 4f)
        DesignShape.HangingSign -> Hole(0.5f, 0.12f, 4f)
        DesignShape.Mountains, DesignShape.Skyline -> Hole(0.5f, 0.07f, 5f)
        else -> null
    }

    /** A tab under a standing piece, which pushes into a slot in its base: its centre (fraction of the width) and width in mm. */
    data class Tab(val x: Float, val widthMm: Float)

    fun tabs(shape: DesignShape): List<Tab> = when (shape) {
        DesignShape.Plaque, DesignShape.ArchPlaque -> listOf(Tab(0.22f, 24f), Tab(0.78f, 24f))
        DesignShape.StandingSign -> listOf(Tab(0.25f, 20f), Tab(0.75f, 20f))
        DesignShape.Controller -> listOf(Tab(0.18f, 14f), Tab(0.82f, 14f))
        DesignShape.PixelHeart -> listOf(Tab(0.5f, 20f))
        else -> emptyList()
    }

    /** How deep a stand's base is (front to back), in mm. */
    const val BASE_DEPTH_MM = 50f

    // -- Photo frames: the window the photo shows through (fractions of the frame). Sized for a 6 × 4 in (152 × 102 mm) print.
    private fun frameWindow(shape: DesignShape): Rect = when (shape) {
        DesignShape.FramePortrait -> Rect(32f / 154f, 22f / 200f, 122f / 154f, 162f / 200f)
        else -> Rect(30f / 200f, 22f / 154f, 170f / 200f, 112f / 154f)
    }

    // -- Phone stand: the front panel's slot (from the bottom edge) that the kickstand slides into.
    const val PHONE_PANEL_WIDTH_MM = 90f
    const val PHONE_SLOT_LENGTH_MM = 40f

    /** Desk organiser box sizes (outside, mm): front height, back height, depth. The width is the front panel's. */
    const val ORGANISER_FRONT_MM = 80f
    const val ORGANISER_BACK_MM = 110f
    const val ORGANISER_DEPTH_MM = 100f

    // ---------------------------------------------------------------------------------------------------------------
    // Outlines (in any units: [b] is the piece's box)

    private val star5: RoundedPolygon by lazy {
        RoundedPolygon.star(numVerticesPerRadius = 5, innerRadius = 0.5f, rounding = CornerRounding(0.06f)).normalized()
    }

    fun outline(shape: DesignShape, b: Rect): Path? {
        val l = b.left
        val t = b.top
        val w = b.width
        val h = b.height
        fun px(x: Float) = l + x * w
        fun py(y: Float) = t + y * h
        fun rr(x0: Float, y0: Float, x1: Float, y1: Float, r: Float) = Path().apply { addRoundRect(RoundRect(Rect(px(x0), py(y0), px(x1), py(y1)), CornerRadius(r))) }
        fun union(paths: List<Path>): Path = paths.reduce { acc, p -> Path.combine(PathOperation.Union, acc, p) }
        return when (shape) {
            DesignShape.Plaque -> rr(0f, 0f, 1f, 1f, h * 0.16f)
            DesignShape.ArchPlaque -> Path().apply {
                moveTo(l, t + h)
                lineTo(l, t + h * 0.5f)
                cubicTo(l, t + h * 0.12f, l + w * 0.24f, t, l + w * 0.5f, t)
                cubicTo(l + w * 0.76f, t, l + w, t + h * 0.12f, l + w, t + h * 0.5f)
                lineTo(l + w, t + h)
                close()
            }
            DesignShape.Controller -> union(
                listOf(
                    rr(0.05f, 0f, 0.95f, 0.64f, h * 0.24f),
                    Path().apply { addRoundRect(RoundRect(Rect(px(0f), py(0.18f), px(0.36f), py(1f)), CornerRadius(w * 0.1f), CornerRadius(w * 0.1f), CornerRadius(w * 0.035f), CornerRadius(w * 0.035f))) },
                    Path().apply { addRoundRect(RoundRect(Rect(px(0.64f), py(0.18f), px(1f), py(1f)), CornerRadius(w * 0.1f), CornerRadius(w * 0.1f), CornerRadius(w * 0.035f), CornerRadius(w * 0.035f))) },
                ),
            )
            DesignShape.PixelHeart -> {
                val rows = listOf(".XXX.XXX.", "XXXXXXXXX", "XXXXXXXXX", "XXXXXXXXX", ".XXXXXXX.", "..XXXXX..", "...XXX...")
                val cells = mutableListOf<Path>()
                rows.forEachIndexed { r, row ->
                    // One rectangle per run of filled cells, so the union stays simple.
                    val first = row.indexOf('X')
                    val runs = row.split('.').filter { it.isNotEmpty() }
                    var x = first
                    runs.forEach { run ->
                        cells += Path().apply { addRect(Rect(px(x / 9f), py(r / 7f), px((x + run.length) / 9f), py((r + 1) / 7f))) }
                        x += run.length
                        while (x < row.length && row[x] == '.') x++
                    }
                }
                union(cells)
            }
            DesignShape.Mountains, DesignShape.Skyline -> rr(0f, 0f, 1f, 1f, min(w, h) * 0.04f)
            DesignShape.Bauble -> {
                val capH = (h - w).coerceAtLeast(h * 0.1f)
                union(
                    listOf(
                        Path().apply { addOval(Rect(l, t + h - w, l + w, t + h)) },
                        Path().apply { addRoundRect(RoundRect(Rect(px(0.32f), t, px(0.68f), t + capH + w * 0.06f), CornerRadius(w * 0.04f))) },
                    ),
                )
            }
            DesignShape.Star -> star5.toPath(b, rotationDegrees = -90f).fillTo(b)
            DesignShape.Tree -> Path().apply {
                val pts = listOf(
                    0.5f to 0f, 0.72f to 0.3f, 0.62f to 0.3f, 0.86f to 0.58f, 0.74f to 0.58f, 1f to 0.88f, 0.6f to 0.88f,
                    0.6f to 1f, 0.4f to 1f, 0.4f to 0.88f, 0f to 0.88f, 0.26f to 0.58f, 0.14f to 0.58f, 0.38f to 0.3f, 0.28f to 0.3f,
                )
                moveTo(px(pts[0].first), py(pts[0].second))
                pts.drop(1).forEach { (x, y) -> lineTo(px(x), py(y)) }
                close()
            }
            DesignShape.PhonePanel -> {
                val slotW = w * ProductPieces.SLOT_MM / PHONE_PANEL_WIDTH_MM
                val slotH = h * PHONE_SLOT_LENGTH_MM / longestSideMm(shape)!!
                val slot = Path().apply { addRect(Rect(l + w / 2f - slotW / 2f, t + h - slotH, l + w / 2f + slotW / 2f, t + h + 1f)) }
                Path.combine(PathOperation.Difference, rr(0f, 0f, 1f, 1f, w * 0.1f), slot)
            }
            DesignShape.HangingSign, DesignShape.StandingSign -> rr(0f, 0f, 1f, 1f, h * 0.12f)
            DesignShape.FrameLandscape, DesignShape.FramePortrait -> {
                val win = frameWindow(shape)
                val m = min(w, h)
                Path.combine(PathOperation.Difference, rr(0f, 0f, 1f, 1f, m * 0.03f), rr(win.left, win.top, win.right, win.bottom, m * 0.01f))
            }
            DesignShape.Organiser -> rr(0f, 0f, 1f, 1f, h * 0.02f)
            else -> null
        }
    }

    /** Things engraved on every piece of this shape (the controller's d-pad and buttons). */
    fun motif(shape: DesignShape, b: Rect): List<Path> {
        if (shape != DesignShape.Controller) return emptyList()
        val w = b.width
        val h = b.height
        val arm = w * 0.035f
        val len = w * 0.075f
        val pad = Offset(b.left + w * 0.18f, b.top + h * 0.38f)
        val dpad = Path.combine(
            PathOperation.Union,
            Path().apply { addRoundRect(RoundRect(Rect(pad.x - len, pad.y - arm / 2f, pad.x + len, pad.y + arm / 2f), CornerRadius(arm * 0.2f))) },
            Path().apply { addRoundRect(RoundRect(Rect(pad.x - arm / 2f, pad.y - len, pad.x + arm / 2f, pad.y + len), CornerRadius(arm * 0.2f))) },
        )
        val buttons = Offset(b.left + w * 0.82f, b.top + h * 0.38f)
        val r = w * 0.022f
        val gap = w * 0.048f
        val dots = listOf(Offset(0f, -gap), Offset(gap, 0f), Offset(0f, gap), Offset(-gap, 0f)).map { o -> Path().apply { addOval(Rect(buttons + o, r)) } }
        return listOf(dpad) + dots
    }

    /**
     * Layered wall art's front layers, back to front, each inside the back plate [b] and resting on its bottom edge.
     * The laser cuts each as its own piece; they're glued on in this order.
     */
    fun wallArtLayers(shape: DesignShape, b: Rect, plate: Path): List<Path> {
        val l = b.left
        val t = b.top
        val w = b.width
        val h = b.height
        fun ridge(points: List<Pair<Float, Float>>): Path = Path().apply {
            moveTo(l, t + h)
            points.forEach { (x, y) -> lineTo(l + x * w, t + y * h) }
            lineTo(l + w, t + h)
            close()
        }
        fun blocks(list: List<Triple<Float, Float, Float>>): Path = list
            .map { (x0, x1, top) -> Path().apply { addRect(Rect(l + x0 * w, t + top * h, l + x1 * w, t + h)) } }
            .reduce { acc, p -> Path.combine(PathOperation.Union, acc, p) }
        val layers = when (shape) {
            DesignShape.Mountains -> listOf(
                ridge(listOf(0f to 0.62f, 0.12f to 0.48f, 0.22f to 0.56f, 0.38f to 0.36f, 0.5f to 0.48f, 0.62f to 0.4f, 0.78f to 0.56f, 0.9f to 0.46f, 1f to 0.55f)),
                ridge(listOf(0f to 0.72f, 0.15f to 0.6f, 0.3f to 0.7f, 0.45f to 0.58f, 0.6f to 0.68f, 0.75f to 0.6f, 0.88f to 0.7f, 1f to 0.64f)),
                ridge(listOf(0f to 0.84f, 0.2f to 0.77f, 0.4f to 0.86f, 0.55f to 0.8f, 0.75f to 0.88f, 0.9f to 0.79f, 1f to 0.84f)),
            )
            DesignShape.Skyline -> listOf(
                blocks(listOf(Triple(0f, 0.12f, 0.46f), Triple(0.12f, 0.2f, 0.56f), Triple(0.2f, 0.3f, 0.34f), Triple(0.3f, 0.42f, 0.5f), Triple(0.42f, 0.5f, 0.4f), Triple(0.5f, 0.6f, 0.36f), Triple(0.6f, 0.7f, 0.5f), Triple(0.7f, 0.82f, 0.38f), Triple(0.82f, 0.9f, 0.54f), Triple(0.9f, 1f, 0.44f))),
                blocks(listOf(Triple(0f, 0.1f, 0.66f), Triple(0.1f, 0.24f, 0.6f), Triple(0.24f, 0.34f, 0.7f), Triple(0.34f, 0.46f, 0.58f), Triple(0.46f, 0.58f, 0.68f), Triple(0.58f, 0.66f, 0.6f), Triple(0.66f, 0.8f, 0.7f), Triple(0.8f, 0.9f, 0.62f), Triple(0.9f, 1f, 0.7f))),
                blocks(listOf(Triple(0f, 0.16f, 0.82f), Triple(0.16f, 0.26f, 0.78f), Triple(0.26f, 0.44f, 0.86f), Triple(0.44f, 0.56f, 0.8f), Triple(0.56f, 0.72f, 0.85f), Triple(0.72f, 0.84f, 0.79f), Triple(0.84f, 1f, 0.84f))),
            )
            else -> emptyList()
        }
        // Each layer stays inside the plate's rounded corners.
        return layers.map { Path.combine(PathOperation.Intersect, it, plate) }
    }

    // ---------------------------------------------------------------------------------------------------------------
    // The extra pieces cut with the main one, in millimetres (each with its top-left corner at 0, 0)

    /** A piece cut alongside the engraved one: its [name] (for the file and the job sheet) and its cut lines. */
    class Part(val name: String, val cut: List<Path>, val widthMm: Float, val heightMm: Float)

    private fun rect(w: Float, h: Float, r: Float = 0f) = Path().apply { addRoundRect(RoundRect(Rect(0f, 0f, w, h), CornerRadius(r))) }

    /** The main piece's [outlineMm] with its tabs added under its bottom edge (for standing pieces). */
    fun withTabs(shape: DesignShape, outlineMm: Path, widthMm: Float, heightMm: Float): Path {
        val tabs = tabs(shape)
        if (tabs.isEmpty()) return outlineMm
        return tabs.fold(outlineMm) { acc, tab ->
            val cx = tab.x * widthMm
            // Overlaps the piece by 2 mm, so the tab joins a rounded bottom (the controller's grips) cleanly.
            val r = Path().apply { addRect(Rect(cx - tab.widthMm / 2f, heightMm - 2f, cx + tab.widthMm / 2f, heightMm + THICKNESS_MM)) }
            Path.combine(PathOperation.Union, acc, r)
        }
    }

    /** Everything else to cut for this product, besides the engraved piece of [widthMm] × [heightMm]. */
    fun extraParts(shape: DesignShape, widthMm: Float, heightMm: Float): List<Part> {
        val tabs = tabs(shape)
        if (tabs.isNotEmpty()) {
            // A base with a slot under each tab, the piece standing across its middle.
            val baseW = (widthMm * 0.92f).coerceIn(70f, 180f)
            val depth = BASE_DEPTH_MM
            val offset = (baseW - widthMm) / 2f
            val base = Path.combine(
                PathOperation.Difference,
                rect(baseW, depth, 8f),
                tabs.map { tab ->
                    val cx = offset + tab.x * widthMm
                    Path().apply { addRect(Rect(cx - tab.widthMm / 2f, depth / 2f - SLOT_MM / 2f, cx + tab.widthMm / 2f, depth / 2f + SLOT_MM / 2f)) }
                }.reduce { a, p -> Path.combine(PathOperation.Union, a, p) },
            )
            return listOf(Part("Base", listOf(base), baseW, depth))
        }
        return when (shape) {
            DesignShape.Mountains, DesignShape.Skyline -> {
                val plate = outline(shape, Rect(0f, 0f, widthMm, heightMm))!!
                wallArtLayers(shape, Rect(0f, 0f, widthMm, heightMm), plate).mapIndexed { i, layer ->
                    val top = layer.getBounds().top
                    layer.translate(Offset(0f, -top))
                    Part("Layer ${i + 1} of 3 (glue on ${if (i == 0) "the back plate" else "layer $i"}, bottom edges lined up)", listOf(layer), widthMm, heightMm - top)
                }
            }
            DesignShape.PhonePanel -> listOf(phoneKickstand(heightMm))
            DesignShape.FrameLandscape, DesignShape.FramePortrait -> {
                val back = rect(widthMm, heightMm, min(widthMm, heightMm) * 0.03f)
                // An easel leg glued to the back, its top edge about half-way up.
                val legH = heightMm * 0.62f
                val leg = Path().apply {
                    moveTo(4f, 0f); lineTo(26f, 0f); lineTo(30f, legH); lineTo(0f, legH); close()
                }
                listOf(Part("Back (put the photo behind the frame, then glue the back on round the edges)", listOf(back), widthMm, heightMm), Part("Easel leg (glue its narrow end to the back's middle)", listOf(leg), 30f, legH))
            }
            DesignShape.Organiser -> {
                val t = THICKNESS_MM
                val sideD = ORGANISER_DEPTH_MM - 2f * t
                val side = Path().apply {
                    moveTo(0f, ORGANISER_BACK_MM - ORGANISER_FRONT_MM); lineTo(sideD, 0f); lineTo(sideD, ORGANISER_BACK_MM); lineTo(0f, ORGANISER_BACK_MM); close()
                }
                val dividerH = (ORGANISER_FRONT_MM + ORGANISER_BACK_MM) / 2f - 8f
                listOf(
                    Part("Back", listOf(rect(widthMm, ORGANISER_BACK_MM)), widthMm, ORGANISER_BACK_MM),
                    Part("Left side (low end at the front)", listOf(side), sideD, ORGANISER_BACK_MM),
                    Part("Right side (low end at the front)", listOf(Path().apply { addPath(side) }), sideD, ORGANISER_BACK_MM),
                    Part("Divider (half-way between front and back)", listOf(rect(widthMm - 2f * t, dividerH)), widthMm - 2f * t, dividerH),
                    Part("Base (everything is glued on top of it)", listOf(rect(widthMm, ORGANISER_DEPTH_MM)), widthMm, ORGANISER_DEPTH_MM),
                )
            }
            else -> emptyList()
        }
    }

    /** How far the phone stand leans back, from flat (degrees). */
    const val PHONE_ANGLE_DEG = 70f

    /**
     * The phone stand's kickstand, seen from the side (front on the left). The front panel slides down onto it: the
     * panel's slot takes the kickstand's lower part, the panel then rests against the kickstand's slanted edge, and
     * the phone sits on the ledge in front of it.
     */
    private fun phoneKickstand(panelMm: Float): Part {
        val a = Math.toRadians(PHONE_ANGLE_DEG.toDouble())
        val ca = cos(a).toFloat()
        val sa = sin(a).toFloat()
        val t = THICKNESS_MM
        val f = 18f // where the panel's front face meets the ground
        val lipX = 4f
        val lipTop = 16f
        val ledge = 6f
        val length = 95f
        // Points with y going up; flipped at the end.
        fun front(v: Float) = Offset(f + v * ca / sa, v) // the panel's front face at height v
        val slotTop = PHONE_SLOT_LENGTH_MM * sa // height of the panel slot's top end
        val support = panelMm * 0.7f * sa // how high the kickstand supports the panel
        val n = Offset(sa, -ca) * t // across the panel, front face to back face
        val f1 = front(slotTop)
        val b1 = f1 + n
        val b2 = front(support) + n
        val pts = listOf(
            Offset(0f, 0f), Offset(0f, lipTop), Offset(lipX, lipTop), Offset(lipX, ledge), front(ledge),
            f1, b1, b2, Offset(b2.x + 6f, b2.y), Offset(length, 12f), Offset(length, 0f),
        )
        val height = pts.maxOf { it.y }
        val path = Path().apply {
            moveTo(pts[0].x, height - pts[0].y)
            pts.drop(1).forEach { lineTo(it.x, height - it.y) }
            close()
        }
        return Part("Kickstand (slide the front panel's slot down onto it)", listOf(path), length, height)
    }
}
