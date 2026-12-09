package com.woodimension.app.data.photos

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/** The photo check really runs on the phone (model loads, LiteRT works) and lets ordinary pictures through. */
@RunWith(AndroidJUnit4::class)
class PhotoCheckDeviceTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test fun aPhotoOfAWoodenTagPasses() = runBlocking {
        val photo = BitmapFactory.decodeResource(context.resources, com.woodimension.app.R.drawable.wood_tag_large)
        assertEquals(PhotoCheck.Result.Ok, PhotoCheck.check(context, photo))
    }

    @Test fun aSimpleDrawingPasses() = runBlocking {
        val drawing = Bitmap.createBitmap(640, 480, Bitmap.Config.ARGB_8888)
        Canvas(drawing).apply {
            drawColor(Color.rgb(135, 190, 235))
            drawCircle(500f, 100f, 60f, Paint().apply { color = Color.YELLOW })
            drawRect(0f, 340f, 640f, 480f, Paint().apply { color = Color.rgb(60, 140, 60) })
        }
        assertEquals(PhotoCheck.Result.Ok, PhotoCheck.check(context, drawing))
    }
}
