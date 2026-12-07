package com.woodimension.app.ui.studio

import android.content.Context
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import com.woodimension.app.R
import com.woodimension.app.data.model.Design
import com.woodimension.app.data.model.DesignShape
import com.woodimension.app.data.model.KeychainSize
import com.woodimension.app.data.model.ProductCategory
import com.woodimension.app.data.model.WoodType

/**
 * Photos of real Woodimension pieces, used as the wood in the preview and in AR. Each one is the empty face of a real
 * piece, straightened to its exact outline (the same millimetres as the app's geometry), with the lighting evened out
 * and everything outside the wood (desk, hole) filled with the piece's own grain, so no background is ever shown.
 *
 * Only pieces that have been photographed have one; the rest keep the drawn wood. To add a shape, add its three
 * sizes as res/drawable-nodpi/wood_<shape>_<size>.webp (12 px per mm) and list them in [resFor].
 */
object WoodPhotos {
    fun resFor(design: Design): Int? {
        if (design.category != ProductCategory.Keychain || design.wood != WoodType.Birch) return null
        return when (design.shape) {
            DesignShape.Tag -> when (design.size) {
                KeychainSize.Small -> R.drawable.wood_tag_small
                KeychainSize.Medium -> R.drawable.wood_tag_medium
                KeychainSize.Large -> R.drawable.wood_tag_large
            }
            else -> null
        }
    }

    private val cache = LruCache<Int, ImageBitmap>(3)

    fun load(context: Context, design: Design): ImageBitmap? {
        val res = resFor(design) ?: return null
        cache.get(res)?.let { return it }
        return runCatching {
            BitmapFactory.decodeResource(context.resources, res, BitmapFactory.Options().apply { inScaled = false }).asImageBitmap()
        }.getOrNull()?.also { cache.put(res, it) }
    }
}

/** The real wood photo for [design], or null when its shape hasn't been photographed yet. */
@Composable
fun rememberWoodPhoto(design: Design): ImageBitmap? {
    val context = LocalContext.current
    return remember(design.category, design.shape, design.size, design.wood) { WoodPhotos.load(context, design) }
}
