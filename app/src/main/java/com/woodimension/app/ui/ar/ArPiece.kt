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
 * the same outline in a darker wood tone for the edge, and its real size.
 */
class ArPiece(val design: Design, val top: Bitmap, val edge: Bitmap, val size: PieceSize)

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
        // The edge only needs the outline, so its texture is small.
        val edgeScale = minOf(1f, EDGE_TEXTURE.toFloat() / maxOf(top.width, top.height))
        val edge = createBitmap((top.width * edgeScale).toInt().coerceAtLeast(1), (top.height * edgeScale).toInt().coerceAtLeast(1))
        Canvas(edge).apply {
            scale(edgeScale, edgeScale)
            drawBitmap(top, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG))
            drawColor(EDGE_COLOUR, PorterDuff.Mode.SRC_IN)
        }
        return ArPiece(design, top, edge, design.pieceSize())
    }

    private const val MAX_TEXTURE = 1024
    private const val EDGE_TEXTURE = 256
    /** The cut edge of birch plywood, a little darker than its face. */
    private const val EDGE_COLOUR = 0xFFB58A5A.toInt()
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
