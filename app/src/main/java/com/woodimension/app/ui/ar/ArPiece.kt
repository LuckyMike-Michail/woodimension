package com.woodimension.app.ui.ar

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asAndroidPath
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import com.google.ar.core.ArCoreApk
import com.woodimension.app.data.model.Design
import com.woodimension.app.data.model.PieceSize
import com.woodimension.app.data.model.ProductCategory
import com.woodimension.app.data.model.pieceSize
import com.woodimension.app.ui.studio.pieceCutout

/**
 * A design ready to stand in a room: its top face cut to the piece's outline (transparent around it and in any hole),
 * the edge as layers of the same outline from the bottom up, coloured like a real laser-cut edge, and its real size.
 */
class ArPiece(val design: Design, val top: Bitmap, val edgeLayers: List<Bitmap>, val size: PieceSize)

object ArPieces {
    /** AR 1 covers the flat pieces; standing ones and wall art come later. */
    val flatCategories = setOf(ProductCategory.Keychain, ProductCategory.Bookmark, ProductCategory.Coaster)

    /** The piece the AR screen shows next (handed over in memory only; nothing is saved). */
    @Volatile var pending: ArPiece? = null

    /** Cuts [preview] (Creative Studio's live preview) to the piece's outline. */
    fun make(design: Design, preview: ImageBitmap): ArPiece {
        val source = preview.asAndroidBitmap().let { if (it.config == Bitmap.Config.HARDWARE) it.copy(Bitmap.Config.ARGB_8888, false) else it }
        val (bounds, outline) = pieceCutout(design, Size(source.width.toFloat(), source.height.toFloat()))
        val w = bounds.width.toInt().coerceAtLeast(1)
        val h = bounds.height.toInt().coerceAtLeast(1)
        val cut = createBitmap(w, h)
        Canvas(cut).apply {
            translate(-bounds.left, -bounds.top)
            clipPath(outline.asAndroidPath())
            drawBitmap(source, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG))
        }
        // Textures stay small: plenty for a few centimetres of wood.
        val longest = maxOf(w, h)
        val top = if (longest > MAX_TEXTURE) cut.scale(w * MAX_TEXTURE / longest, h * MAX_TEXTURE / longest).also { cut.recycle() } else cut
        // The edge only needs the outline, so its textures are small: one per colour of the cut edge.
        val edgeScale = minOf(1f, EDGE_TEXTURE.toFloat() / maxOf(top.width, top.height))
        val tones = EDGE_PLIES.distinct().associateWith { colour ->
            createBitmap((top.width * edgeScale).toInt().coerceAtLeast(1), (top.height * edgeScale).toInt().coerceAtLeast(1)).also {
                Canvas(it).apply {
                    scale(edgeScale, edgeScale)
                    drawBitmap(top, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG))
                    drawColor(colour, PorterDuff.Mode.SRC_IN)
                }
            }
        }
        return ArPiece(design, top, EDGE_PLIES.map { tones.getValue(it) }, design.pieceSize())
    }

    private const val MAX_TEXTURE = 1024
    private const val EDGE_TEXTURE = 256

    /**
     * The laser-cut edge of 3 mm birch plywood, bottom to top in quarter millimetres, from photos of real pieces:
     * three plies burnt dark brown by the laser, with the lighter glue lines between them.
     */
    private const val BURNT = 0xFF3E322B.toInt()
    private const val BURNT_MIDDLE = 0xFF4A3B30.toInt()
    private const val GLUE = 0xFF6E6358.toInt()
    private val EDGE_PLIES = listOf(
        BURNT, BURNT, BURNT, GLUE,
        BURNT_MIDDLE, BURNT_MIDDLE, BURNT_MIDDLE, GLUE,
        BURNT, BURNT, BURNT, BURNT,
    )
}

/** Whether this phone can show AR: Google Play Services for AR is installed, or can be. */
enum class ArSupport { Supported, Checking, Unsupported }

fun arSupport(context: Context): ArSupport = runCatching {
    val availability = ArCoreApk.getInstance().checkAvailability(context)
    when {
        availability.isSupported -> ArSupport.Supported
        availability.isTransient -> ArSupport.Checking
        else -> ArSupport.Unsupported
    }
}.getOrDefault(ArSupport.Unsupported)
