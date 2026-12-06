package com.woodimension.app.ui.studio

import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Region
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.vector.PathParser
import com.woodimension.app.data.model.BackPictures
import com.woodimension.app.data.model.Design
import com.woodimension.app.data.model.LogoSide
import com.woodimension.app.data.model.ProductCategory
import com.woodimension.app.data.model.DesignShape
import com.woodimension.app.data.model.WoodimensionLogo
import com.woodimension.app.data.model.pieceSize
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/** A circle, in millimetres. */
data class MmCircle(val cx: Float, val cy: Float, val r: Float)

/**
 * A keychain's back as you see it turned over left to right (so the Rounded Tag's hole is on the right), in
 * millimetres with the top-left corner at 0, 0. Every shape is the same left to right, so the cut outline fits both
 * ways round and the back engraves after simply flipping the piece over.
 */
class BackLayout(
    val widthMm: Float,
    val heightMm: Float,
    val outline: android.graphics.Path,
    val hole: MmCircle?,
    /** The logo: a ring with the W inside. */
    val logo: MmCircle,
    /** Personalised backs: the short divider line, and where the text or picture goes. */
    val divider: Pair<Offset, Offset>?,
    val content: Rect?,
)

private const val MARGIN_MM = 2.5f

fun backLayout(design: Design): BackLayout? {
    if (design.category != ProductCategory.Keychain) return null
    val piece = design.pieceSize()
    val w = piece.widthMm
    val h = piece.heightMm
    // The front's hole, in millimetres, mirrored left to right.
    val front = layoutFor(design, Size(1000f, 1000f))
    val scale = w / front.bounds.width
    val hole = front.hole?.let { MmCircle(w - (it.x - front.bounds.left) * scale, (it.y - front.bounds.top) * scale, front.holeRadius * scale) }
    val outline = design.outline(Rect(0f, 0f, w, h)).asAndroidPath().apply {
        transform(Matrix().apply { setScale(-1f, 1f, w / 2f, 0f) })
    }
    // A region at 20 points per mm, to test what fits inside the outline.
    val region = Region().apply {
        val big = android.graphics.Path(outline).apply { transform(Matrix().apply { setScale(20f, 20f) }) }
        setPath(big, Region(0, 0, (w * 20).toInt() + 2, (h * 20).toInt() + 2))
    }
    fun inside(x: Float, y: Float) = region.contains((x * 20).toInt(), (y * 20).toInt())
    fun clearOfHole(x: Float, y: Float, r: Float) = hole == null || hypot(x - hole.cx, y - hole.cy) >= r + hole.r + 1.2f
    fun circleFits(cx: Float, cy: Float, r: Float): Boolean =
        clearOfHole(cx, cy, r) && (0 until 32).all { i ->
            val a = i * Math.PI * 2 / 32
            inside(cx + (r * cos(a)).toFloat(), cy + (r * sin(a)).toFloat())
        }

    if (!design.backCustom) {
        // The badge: the most top-right spot where it fits, inside the outline and clear of the hole (on the heart, whose
        // hole is in the right lobe from the back, that's high up on the other lobe; on small shapes, down the right side).
        val r = WoodimensionLogo.BADGE_MM / 2f
        var at = Offset(w / 2f, h / 2f)
        var best = -Float.MAX_VALUE
        var y = r
        while (y <= h - r) {
            var x = r
            while (x <= w - r) {
                val score = x - y
                if (score > best && circleFits(x, y, r + 0.8f)) { best = score; at = Offset(x, y) }
                x += 0.5f
            }
            y += 0.5f
        }
        return BackLayout(w, h, outline, hole, MmCircle(at.x, at.y, r), null, null)
    }

    // A personalised back: the free area (inside the edge margin, beside or below the hole)...
    var free = Rect(MARGIN_MM, MARGIN_MM, w - MARGIN_MM, h - MARGIN_MM)
    if (hole != null) {
        free = if (design.shape == DesignShape.Tag) free.copy(right = min(free.right, hole.cx - hole.r - MARGIN_MM))
        else free.copy(top = maxOf(free.top, hole.cy + hole.r + 2f))
    }
    // Hearts and shields narrow towards their point: start from their wide upper-middle part.
    if (design.shape == DesignShape.Heart) free = Rect(maxOf(free.left, w * 0.16f), free.top, minOf(free.right, w * 0.84f), minOf(free.bottom, h * 0.64f))
    if (design.shape == DesignShape.Shield) free = free.copy(bottom = minOf(free.bottom, h * 0.78f))
    // ...shrunk towards its middle until it sits inside the shape (circles, hearts and flowers narrow at the edges).
    fun rectFits(r: Rect) = listOf(
        r.topLeft, r.topRight, r.bottomLeft, r.bottomRight, Offset(r.center.x, r.top), Offset(r.center.x, r.bottom),
        Offset(r.left, r.center.y), Offset(r.right, r.center.y),
    ).all { inside(it.x, it.y) }
    var tries = 0
    while (!rectFits(free) && tries++ < 60) {
        free = Rect(free.left + free.width * 0.02f, free.top + free.height * 0.02f, free.right - free.width * 0.02f, free.bottom - free.height * 0.02f)
    }
    val gap = 2.5f
    // Logo above or below needs a usable strip for the text or picture (about 6 mm); small pieces with the hole at
    // the top don't have that, so there the logo goes beside it instead (Top on the left, Bottom on the right).
    val stackRoom = free.height - min(free.width, free.height * 0.42f) - gap * 2
    val side = when {
        design.backLogoSide == LogoSide.Top && stackRoom < 6f -> LogoSide.Left
        design.backLogoSide == LogoSide.Bottom && stackRoom < 6f -> LogoSide.Right
        else -> design.backLogoSide
    }
    val sideways = side == LogoSide.Left || side == LogoSide.Right
    val logoRect: Rect
    val content: Rect
    val divider: Pair<Offset, Offset>
    if (sideways) {
        val lw = min(free.height, free.width * 0.36f)
        if (side == LogoSide.Left) {
            logoRect = Rect(free.left, free.top, free.left + lw, free.bottom)
            content = Rect(free.left + lw + gap * 2, free.top, free.right, free.bottom)
        } else {
            logoRect = Rect(free.right - lw, free.top, free.right, free.bottom)
            content = Rect(free.left, free.top, free.right - lw - gap * 2, free.bottom)
        }
        val x = if (side == LogoSide.Left) logoRect.right + gap else logoRect.left - gap
        val half = free.height * 0.3f
        divider = Offset(x, free.center.y - half) to Offset(x, free.center.y + half)
    } else {
        val lh = min(free.width, free.height * 0.42f)
        if (side == LogoSide.Top) {
            logoRect = Rect(free.left, free.top, free.right, free.top + lh)
            content = Rect(free.left, free.top + lh + gap * 2, free.right, free.bottom)
        } else {
            logoRect = Rect(free.left, free.bottom - lh, free.right, free.bottom)
            content = Rect(free.left, free.top, free.right, free.bottom - lh - gap * 2)
        }
        val y = if (side == LogoSide.Top) logoRect.bottom + gap else logoRect.top - gap
        val half = free.width * 0.25f
        divider = Offset(free.center.x - half, y) to Offset(free.center.x + half, y)
    }
    val logoR = min(logoRect.width, logoRect.height) / 2f * 0.95f
    return BackLayout(w, h, outline, hole, MmCircle(logoRect.center.x, logoRect.center.y, logoR), divider, content)
}

/** The logo as filled shapes, ready to engrave: a thin ring with the W inside. */
fun logoShapes(c: MmCircle): List<android.graphics.Path> {
    val ringWidth = c.r * 0.13f
    val ring = android.graphics.Path().also { out ->
        Paint().apply { style = Paint.Style.STROKE; strokeWidth = ringWidth }
            .getFillPath(android.graphics.Path().apply { addCircle(c.cx, c.cy, c.r - ringWidth / 2f, android.graphics.Path.Direction.CW) }, out)
    }
    val wWidth = c.r * 2f * 0.56f
    val wHeight = wWidth / WoodimensionLogo.ASPECT
    val w = PathParser().parsePathString(WoodimensionLogo.PATH).toPath().asAndroidPath().apply {
        transform(Matrix().apply {
            setScale(wHeight, wHeight)
            postTranslate(c.cx - wWidth / 2f, c.cy - wHeight / 2f)
        })
    }
    return listOf(ring, w)
}

/** A built-in picture as a filled shape, fitted into [box] (at most 80 % of its smaller side). */
fun pictureShape(id: String, box: Rect): android.graphics.Path {
    val side = min(box.width, box.height) * 0.8f
    return PathParser().parsePathString(BackPictures.byId(id).pathData).toPath().asAndroidPath().apply {
        transform(Matrix().apply {
            setScale(side / 24f, side / 24f)
            postTranslate(box.center.x - side / 2f, box.center.y - side / 2f)
        })
    }
}

/** The divider line as a filled shape (0.6 mm wide, round ends). */
fun dividerShape(line: Pair<Offset, Offset>): android.graphics.Path = android.graphics.Path().also { out ->
    Paint().apply { style = Paint.Style.STROKE; strokeWidth = 0.6f; strokeCap = Paint.Cap.ROUND }
        .getFillPath(android.graphics.Path().apply { moveTo(line.first.x, line.first.y); lineTo(line.second.x, line.second.y) }, out)
}

@Suppress("unused") private val keepSqrt = sqrt(1f)
