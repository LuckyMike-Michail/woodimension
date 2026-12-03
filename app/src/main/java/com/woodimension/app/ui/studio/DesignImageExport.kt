package com.woodimension.app.ui.studio

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.core.content.FileProvider
import androidx.core.graphics.createBitmap
import com.woodimension.app.data.model.Design
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Exports the live preview as a PNG image with a short caption, and shares it.
 *
 * The image is written to the app's cache (exports/), which Android may clear at any time, and
 * shared through a FileProvider link that only the chosen app can read. Only the one file being
 * shared is kept: older exports are deleted first. The caption says it's a preview, not an order.
 */
object DesignImageExporter {

    private const val DIRECTORY = "exports"

    /** Builds the PNG from [preview] and returns a shareable content:// link to it. */
    suspend fun export(
        context: Context,
        design: Design,
        preview: ImageBitmap,
        backgroundArgb: Int,
        textArgb: Int,
        gift: Boolean = false,
    ): Uri = withContext(Dispatchers.IO) {
        val source = preview.asAndroidBitmap().let { if (it.config == Bitmap.Config.HARDWARE) it.copy(Bitmap.Config.ARGB_8888, false) else it }
        require(source.width > 0 && source.height > 0) { "Preview has no size" }

        val scale = source.width / 1000f
        val pad = (48 * scale).coerceAtLeast(24f)
        val titleSize = (40 * scale).coerceAtLeast(22f)
        val lineSize = (28 * scale).coerceAtLeast(16f)
        val captionLines = caption(design, gift)
        val captionHeight = pad + titleSize + captionLines.size * lineSize * 1.45f

        val width = source.width + (pad * 2).toInt()
        val height = (source.height + pad * 2 + captionHeight).toInt()
        val output = createBitmap(width, height)
        Canvas(output).apply {
            drawColor(backgroundArgb)
            drawBitmap(source, pad, pad, null)
            val title = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textArgb
                textSize = titleSize
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val body = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textArgb
                alpha = 200
                textSize = lineSize
            }
            var y = source.height + pad * 2 + titleSize
            drawText(if (gift) "Made for you" else design.name.ifBlank { "Woodimension design" }, pad, y, title)
            captionLines.forEach { line ->
                y += lineSize * 1.45f
                drawText(line, pad, y, body)
            }
        }

        val directory = File(context.cacheDir, DIRECTORY).apply { mkdirs() }
        directory.listFiles()?.forEach { it.delete() }
        val file = File(directory, fileName(design))
        file.outputStream().use { output.compress(Bitmap.CompressFormat.PNG, 100, it) }
        output.recycle()
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    /** Opens the share sheet for an exported image. */
    fun share(context: Context, uri: Uri, design: Design, gift: Boolean = false) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, if (gift) "Made for you" else "Woodimension design: ${design.name}")
            clipData = ClipData.newRawUri(design.name, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, "Share design image"))
    }

    /** The gift version leaves out the reference and the order notes (and there's never a price). */
    internal fun caption(design: Design, gift: Boolean = false): List<String> = if (gift) {
        listOfNotNull(
            "${design.shape.displayName} ${design.category.shortName.lowercase()} in ${design.wood.displayName.lowercase()} wood",
            design.text.takeIf { it.isNotBlank() }?.let { "Engraved with \"$it\"" },
            "Cut and engraved by Woodimension.",
        )
    } else listOf(
        "${design.category.shortName} · ${design.wood.displayName} · ${design.shape.displayName}",
        "Text: ${design.text.ifBlank { "none" }} · ${design.font.displayName}, ${design.textSize.label}",
        if (design.reference.isNotBlank()) "Reference ${design.reference}" else "Not saved yet",
        "Preview only, not an order. Made with the Woodimension app.",
    )

    /** "woodimension-WDD-7F3K-92QD.png", or a timestamped name for an unsaved design. */
    internal fun fileName(design: Design): String =
        if (design.reference.isNotBlank()) "woodimension-${design.reference}.png" else "woodimension-design-${System.currentTimeMillis()}.png"
}
