package com.woodimension.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.woodimension.app.data.content.SampleCatalog
import com.woodimension.app.data.model.Design
import com.woodimension.app.data.orders.RequestDocument
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Writes a manufacturing request PDF on a device, opens it with Android's own PdfRenderer and
 * draws page 1, to check it's a valid one-page document with something on it. The page is also
 * saved as request-page.png in the app's files folder, for looking at.
 */
@RunWith(AndroidJUnit4::class)
class RequestPdfRenderTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    private fun render(withPreview: Boolean): Triple<Int, Double, Bitmap> {
        val design = Design(id = 3, name = "Birthday tag", text = "MIKE", reference = "WDD-ABCD-1234")
        val product = SampleCatalog.products.first { it.category == design.category }
        val doc = RequestDocument.from(design, product, "Please centre the text a little lower on the tag, and keep the edges soft.", "WDO-WXYZ-9876", "0.3.0")
        val preview = if (withPreview) Bitmap.createBitmap(420, 300, Bitmap.Config.ARGB_8888).also {
            Canvas(it).apply {
                drawColor(Color.TRANSPARENT)
                drawRoundRect(RectF(20f, 30f, 400f, 270f), 60f, 60f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(222, 190, 140) })
            }
        } else null
        val file = File(context.filesDir, "request.pdf")
        file.outputStream().use { doc.writePdf(it, preview) }
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
            PdfRenderer(fd).use { renderer ->
                val pages = renderer.pageCount
                val page = renderer.openPage(0)
                val bitmap = Bitmap.createBitmap(page.width * 2, page.height * 2, Bitmap.Config.ARGB_8888).also { it.eraseColor(Color.WHITE) }
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                page.close()
                val pixels = IntArray(bitmap.width * bitmap.height).also { bitmap.getPixels(it, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height) }
                val inked = pixels.count { it != Color.WHITE }.toDouble() / pixels.size
                return Triple(pages, inked, bitmap)
            }
        }
    }

    @Test
    fun theRequestIsAValidOnePagePdfWithContent() {
        val (pages, inked, bitmap) = render(withPreview = true)
        assertEquals(1, pages)
        assertTrue("the page has text and a preview on it ($inked)", inked > 0.03)
        File(context.filesDir, "request-page.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun withoutAPreviewItIsStillOnePage() {
        val (pages, inked, _) = render(withPreview = false)
        assertEquals(1, pages)
        assertTrue(inked > 0.005)
    }
}
