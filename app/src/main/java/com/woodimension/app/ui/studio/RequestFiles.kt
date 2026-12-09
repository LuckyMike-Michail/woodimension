package com.woodimension.app.ui.studio

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.core.content.FileProvider
import com.woodimension.app.data.diagnostics.AppErrorLog
import com.woodimension.app.data.orders.OrdersConfig
import com.woodimension.app.data.orders.RequestDocument
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Saving and emailing manufacturing request PDFs (used while the online service isn't set up). */
internal object RequestFiles {
    /** The preview as drawn on the review screen, or null if it couldn't be captured. */
    suspend fun capture(layer: GraphicsLayer): Bitmap? = runCatching {
        layer.toImageBitmap().asAndroidBitmap().let { if (it.config == Bitmap.Config.HARDWARE) it.copy(Bitmap.Config.ARGB_8888, false) else it }
    }.getOrNull()

    /** Writes the PDF to a file the person chose. */
    suspend fun writeToUri(context: Context, uri: Uri, document: RequestDocument, preview: Bitmap?): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openOutputStream(uri, "wt")?.use { document.writePdf(it, preview) } ?: error("No output")
        }.onFailure { AppErrorLog.record("Request PDF", it) }.isSuccess
    }

    /**
     * Opens the email app with the request PDF attached, addressed to Woodimension's orders address. The design's
     * [photos] (kept on this phone) are attached too: the customer sees them and sends the email themselves.
     */
    suspend fun email(context: Context, document: RequestDocument, preview: Bitmap?, photos: List<File> = emptyList()): Boolean {
        if (!OrdersConfig.emailAvailable) return false
        val file = withContext(Dispatchers.IO) {
            runCatching {
                val dir = File(context.cacheDir, "exports").apply { mkdirs() }
                File(dir, "Woodimension request ${document.reference}.pdf").also { f -> f.outputStream().use { document.writePdf(it, preview) } }
            }.onFailure { AppErrorLog.record("Request PDF", it) }.getOrNull()
        } ?: return false
        if (photos.isNotEmpty()) {
            return com.woodimension.app.data.photos.DesignPhotos.email(context, document.reference, photos, document.subject, document.asText(), extra = listOf(file))
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_EMAIL, arrayOf(OrdersConfig.EMAIL_ADDRESS))
            putExtra(Intent.EXTRA_SUBJECT, document.subject)
            putExtra(Intent.EXTRA_TEXT, document.asText())
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return try {
            context.startActivity(Intent.createChooser(send, "Send your request").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (e: ActivityNotFoundException) {
            false
        }
    }
}
