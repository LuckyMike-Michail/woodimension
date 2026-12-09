package com.woodimension.app.data.photos

import android.content.Context
import android.graphics.Bitmap
import com.woodimension.app.data.diagnostics.AppErrorLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import kotlin.math.min

/**
 * Checks a photo for inappropriate content, entirely on this phone: the photo is never sent anywhere to be checked.
 *
 * It uses an open image classifier (nsfw_model by GantMan, MIT licence, assets/photocheck) that sorts a picture into
 * drawings, hentai, neutral, porn and sexy, about 93 % right on its test set. It catches nudity and sexual content.
 * It does NOT recognise violence, hate symbols or hateful words written in a photo: Woodimension's staff check every
 * photo before anything is engraved (Studio asks them to confirm), which is the safety net for what this misses.
 */
object PhotoCheck {
    sealed interface Result {
        data object Ok : Result
        /** The photo can't be used. [reason] is shown to the customer. */
        data class Blocked(val reason: String) : Result
        /** The check couldn't run, so the photo isn't used (failing closed). */
        data object Failed : Result
    }

    private const val MODEL = "photocheck/nsfw_mobilenet_v2.tflite"
    private const val SIZE = 224

    // The model's classes, in its output order.
    private const val HENTAI = 1
    private const val PORN = 3
    private const val SEXY = 4

    /** Nudity or sexual content: blocked from this combined score. */
    const val EXPLICIT_LIMIT = 0.45f
    /** Revealing photos: blocked only when the model is quite sure (beach and swimming photos often score a little). */
    const val REVEALING_LIMIT = 0.85f

    private var interpreter: Interpreter? = null

    @Synchronized
    private fun interpreter(context: Context): Interpreter = interpreter ?: run {
        val fd = context.assets.openFd(MODEL)
        val model = FileInputStream(fd.fileDescriptor).channel.map(FileChannel.MapMode.READ_ONLY, fd.startOffset, fd.declaredLength)
        Interpreter(model, Interpreter.Options().setNumThreads(2)).also { interpreter = it }
    }

    /** The model's scores for [bitmap]: drawings, hentai, neutral, porn, sexy. */
    @Synchronized
    private fun scores(context: Context, bitmap: Bitmap): FloatArray {
        val scaled = Bitmap.createScaledBitmap(bitmap, SIZE, SIZE, true)
        val pixels = IntArray(SIZE * SIZE)
        scaled.getPixels(pixels, 0, SIZE, 0, 0, SIZE, SIZE)
        val input = ByteBuffer.allocateDirect(4 * SIZE * SIZE * 3).order(ByteOrder.nativeOrder())
        // The model was trained on RGB values from 0 to 1.
        pixels.forEach { p ->
            input.putFloat((p shr 16 and 0xFF) / 255f)
            input.putFloat((p shr 8 and 0xFF) / 255f)
            input.putFloat((p and 0xFF) / 255f)
        }
        input.rewind()
        val out = arrayOf(FloatArray(5))
        interpreter(context).run(input, out)
        return out[0]
    }

    /** Is [bitmap] fine to engrave? Looks at the whole photo and at its middle, and blocks if either is inappropriate. */
    suspend fun check(context: Context, bitmap: Bitmap): Result = withContext(Dispatchers.Default) {
        runCatching {
            val soft = if (bitmap.config == Bitmap.Config.HARDWARE) bitmap.copy(Bitmap.Config.ARGB_8888, false) else bitmap
            val side = min(soft.width, soft.height)
            val middle = Bitmap.createBitmap(soft, (soft.width - side) / 2, (soft.height - side) / 2, side, side)
            decide(listOf(scores(context, soft), scores(context, middle)))
        }.getOrElse {
            AppErrorLog.record("Photo check", it)
            Result.Failed
        }
    }

    /** The decision from the model's scores (each: drawings, hentai, neutral, porn, sexy). */
    fun decide(all: List<FloatArray>): Result {
        val explicit = all.any { it[PORN] + it[HENTAI] >= EXPLICIT_LIMIT }
        val revealing = all.any { it[SEXY] >= REVEALING_LIMIT }
        return when {
            explicit -> Result.Blocked("This photo looks like it shows nudity or sexual content, so it can't be engraved.")
            revealing -> Result.Blocked("This photo looks too revealing to engrave. Please choose another photo.")
            else -> Result.Ok
        }
    }
}
