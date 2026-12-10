package com.woodimension.app.data.photos

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.FileProvider
import com.woodimension.app.data.diagnostics.AppErrorLog
import com.woodimension.app.data.model.Design
import com.woodimension.app.data.orders.OrdersConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * The customer's own photos for Creative Studio. They are kept ONLY on this phone, in the app's private storage, and
 * are never uploaded: a request to Woodimension only says that the design has a photo. When the customer requests a
 * design with a photo, the app keeps a copy with the request, and the customer sends it to Woodimension themselves
 * from the request's page (their own email app, like a diagnostics report).
 *
 * Every photo is re-encoded as a plain JPEG, which also drops its hidden details (location, camera, time).
 */
object DesignPhotos {
    private const val DIR = "design_photos"
    private const val ORDER_DIR = "order_photos"

    /** Photos are kept at most this many pixels on their longer side: plenty for engraving a few centimetres. */
    const val MAX_SIDE = 1600

    private val name = Regex("^[a-f0-9-]{36}\\.jpg$")
    private val cache = LruCache<String, ImageBitmap>(6)

    private fun dir(context: Context) = File(context.filesDir, DIR).apply { mkdirs() }
    private fun orderDir(context: Context) = File(context.filesDir, ORDER_DIR).apply { mkdirs() }

    /** The file for a photo name, if it is one of ours and still exists. */
    fun file(context: Context, photo: String): File? =
        photo.takeIf { name.matches(it) }?.let { File(dir(context), it) }?.takeIf { it.exists() }

    /** Reads the picked photo, upright and at most [MAX_SIDE] pixels across. Null if it can't be read. */
    suspend fun decode(context: Context, uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                // ImageDecoder turns the photo the right way up (EXIF orientation) by itself.
                ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
                    val w = info.size.width
                    val h = info.size.height
                    val scale = minOf(1f, MAX_SIDE / max(w, h).toFloat())
                    if (scale < 1f) decoder.setTargetSize((w * scale).roundToInt().coerceAtLeast(1), (h * scale).roundToInt().coerceAtLeast(1))
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }
            } else {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                var sample = 1
                while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_SIDE) sample *= 2
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) }
            }
        }.onFailure { AppErrorLog.record("Photo", it) }.getOrNull()
    }

    /** Keeps [bitmap] as a new photo on this phone and returns its name. */
    suspend fun save(context: Context, bitmap: Bitmap): String? = withContext(Dispatchers.IO) {
        runCatching {
            val photo = UUID.randomUUID().toString() + ".jpg"
            File(dir(context), photo).outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
            photo
        }.onFailure { AppErrorLog.record("Photo", it) }.getOrNull()
    }

    /** The photo for drawing, or null if there isn't one (or it was removed). */
    suspend fun load(context: Context, photo: String): ImageBitmap? {
        if (photo.isEmpty()) return null
        cache.get(photo)?.let { return it }
        return withContext(Dispatchers.IO) {
            val f = file(context, photo) ?: return@withContext null
            runCatching { BitmapFactory.decodeFile(f.path)?.asImageBitmap() }.getOrNull()?.also { cache.put(photo, it) }
        }
    }

    /**
     * Deletes photos no design or draft uses any more ([inUse]). Photos picked in the last hour are kept, in case a
     * design using them hasn't been saved yet.
     */
    suspend fun cleanUp(context: Context, inUse: Set<String>) = withContext(Dispatchers.IO) {
        val recent = System.currentTimeMillis() - 60 * 60 * 1000L
        dir(context).listFiles()?.forEach { f ->
            if (f.name !in inUse && f.lastModified() < recent) {
                f.delete()
                cache.remove(f.name)
            }
        }
    }

    /** The photos named [names] as they are on this phone, for the data export. */
    suspend fun readAll(context: Context, names: Set<String>): Map<String, ByteArray> = withContext(Dispatchers.IO) {
        names.mapNotNull { n -> file(context, n)?.let { f -> runCatching { n to f.readBytes() }.getOrNull() } }.toMap()
    }

    /**
     * Restores photo [photo] from a data export: read, checked on this phone exactly like a newly picked photo (the
     * file could have been changed), and saved only if it passes. True if it's now on the phone.
     */
    suspend fun restore(context: Context, photo: String, bytes: ByteArray): Boolean {
        if (!name.matches(photo)) return false
        val bitmap = withContext(Dispatchers.IO) {
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                var sample = 1
                while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_SIDE) sample *= 2
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
            }.getOrNull()
        } ?: return false
        if (PhotoCheck.check(context, bitmap) != PhotoCheck.Result.Ok) return false
        return withContext(Dispatchers.IO) {
            runCatching { File(dir(context), photo).outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) } }.isSuccess
        }.also { cache.remove(photo) }
    }

    /** Deletes every photo this app keeps (Delete all my data). */
    fun deleteAll(context: Context) {
        dir(context).deleteRecursively()
        orderDir(context).deleteRecursively()
        cache.evictAll()
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Photos kept with a request, for the customer to send themselves

    /** A request's photo file: its first piece as order-<id>-front.jpg, later basket pieces as order-<id>-p<n>-front.jpg. */
    private fun orderFile(context: Context, orderId: Long, side: String, piece: Int = 0) =
        File(orderDir(context), if (piece == 0) "order-$orderId-$side.jpg" else "order-$orderId-p$piece-$side.jpg")

    /**
     * The photo as the customer cropped it, exactly the shape of its space on the piece (the green box in Studio's
     * engraving file), at most [MAX_SIDE] across. Where it's zoomed out, the rest is white (nothing engraved).
     */
    private fun cropped(context: Context, photo: String, crop: com.woodimension.app.data.model.PhotoCrop, aspect: Float): Bitmap? {
        val source = file(context, photo)?.let { BitmapFactory.decodeFile(it.path) } ?: return null
        val w = if (aspect >= 1f) MAX_SIDE else (MAX_SIDE * aspect).roundToInt().coerceAtLeast(1)
        val h = if (aspect >= 1f) (MAX_SIDE / aspect).roundToInt().coerceAtLeast(1) else MAX_SIDE
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(out)
        canvas.drawColor(android.graphics.Color.WHITE)
        val p = crop.place(source.width.toFloat(), source.height.toFloat(), 0f, 0f, w.toFloat(), h.toFloat())
        canvas.drawBitmap(source, null, android.graphics.RectF(p[0], p[1], p[0] + p[2], p[1] + p[3]), android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG))
        return out
    }

    /** The design's photos as cropped (front, then back), each written to [target] for its side. */
    private fun writeCropped(context: Context, design: Design, target: (String) -> File): List<File> {
        val out = mutableListOf<File>()
        if (design.hasPhoto) {
            val aspect = com.woodimension.app.ui.studio.photoSpaceAspect(design) ?: 1f
            cropped(context, design.photo, design.photoCrop, aspect)?.let { b -> target("front").also { f -> f.outputStream().use { b.compress(Bitmap.CompressFormat.JPEG, 92, it) }; out += f } }
        }
        if (design.hasBackPhoto) {
            val aspect = com.woodimension.app.ui.studio.backPhotoSpaceAspect(design) ?: 1f
            cropped(context, design.backPhoto, design.backPhotoCrop, aspect)?.let { b -> target("back").also { f -> f.outputStream().use { b.compress(Bitmap.CompressFormat.JPEG, 92, it) }; out += f } }
        }
        return out
    }

    /** Keeps the design's photos, as cropped, with request [orderId], so editing the design later doesn't change them. */
    suspend fun keepForOrder(context: Context, design: Design, orderId: Long, piece: Int = 0) = withContext(Dispatchers.IO) {
        runCatching { writeCropped(context, design) { side -> orderFile(context, orderId, side, piece) } }
            .onFailure { AppErrorLog.record("Photo", it) }
    }

    /** The design's photos as cropped, ready to attach to an emailed request (in the app's cache). */
    suspend fun croppedForEmail(context: Context, design: Design): List<File> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.cacheDir, "exports/photos").apply { mkdirs() }
            writeCropped(context, design) { side -> File(dir, "photo-$side.jpg") }
        }.onFailure { AppErrorLog.record("Photo", it) }.getOrDefault(emptyList())
    }

    /** The photos kept with request [orderId] (front first), on this phone. */
    fun orderPhotos(context: Context, orderId: Long): List<File> =
        (0 until RequestPiecesMax).flatMap { piece -> listOf("front", "back").map { orderFile(context, orderId, it, piece) } }.filter { it.exists() }

    private const val RequestPiecesMax = com.woodimension.app.data.model.RequestPieces.MAX_PIECES

    /**
     * Opens the customer's email app with the request's photos attached, addressed to Woodimension's orders mailbox.
     * Nothing is sent unless the customer sends the email. [extra] are other files to attach (the request PDF).
     */
    suspend fun email(context: Context, reference: String, photos: List<File>, subject: String, body: String, extra: List<File> = emptyList()): Boolean {
        if (!OrdersConfig.emailAvailable || photos.isEmpty() && extra.isEmpty()) return false
        val uris = withContext(Dispatchers.IO) {
            runCatching {
                val out = File(context.cacheDir, "exports").apply { mkdirs() }
                val copies = photos.map { f ->
                    val side = if (f.name.endsWith("-back.jpg")) "back" else "front"
                    // A basket's later pieces are numbered, so staff know which design each photo is for.
                    val piece = Regex("-p(\\d+)-").find(f.name)?.groupValues?.get(1)?.toIntOrNull()?.let { " piece ${it + 1}" } ?: ""
                    f.copyTo(File(out, "Woodimension photo $reference$piece $side.jpg"), overwrite = true)
                }
                (extra + copies).map { FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", it) }
            }.onFailure { AppErrorLog.record("Photo", it) }.getOrNull()
        } ?: return false
        val send = Intent(if (uris.size == 1) Intent.ACTION_SEND else Intent.ACTION_SEND_MULTIPLE).apply {
            type = if (extra.isEmpty()) "image/jpeg" else "*/*"
            putExtra(Intent.EXTRA_EMAIL, arrayOf(OrdersConfig.EMAIL_ADDRESS))
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
            if (uris.size == 1) putExtra(Intent.EXTRA_STREAM, uris.first()) else putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return try {
            context.startActivity(Intent.createChooser(send, "Send to Woodimension").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (e: ActivityNotFoundException) {
            false
        }
    }
}
