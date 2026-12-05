package com.woodimension.app.data.orders

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.woodimension.app.data.model.CatalogProduct
import com.woodimension.app.data.model.Design
import com.woodimension.app.ui.studio.summaryRows
import com.woodimension.app.ui.studio.dimensionsFor
import com.woodimension.app.ui.studio.priceFor
import java.io.OutputStream
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** Release builds' orders address. Fill in when Woodimension has one, like DiagnosticsConfig. */
object OrdersConfig {
    /**
     * Where emailed manufacturing requests go (Woodimension's own orders mailbox). While it's empty, the review
     * screen offers "Save as PDF" only.
     */
    const val EMAIL_ADDRESS: String = "woodimensionsupportorders@gmail.com"

    val emailAvailable: Boolean get() = EMAIL_ADDRESS.isNotBlank()
}

/**
 * The one-page manufacturing request a customer saves as a PDF or emails to Woodimension while
 * the online service isn't set up. It holds the design and the customer's note only: no name,
 * address or registration code.
 */
data class RequestDocument(
    val reference: String,
    val createdAt: ZonedDateTime,
    val title: String,
    val rows: List<Pair<String, String>>,
    val instructions: String,
    val appVersion: String,
) {
    companion object {
        const val NOTICE = "This is a manufacturing request, not an order. Woodimension checks the design and how it can be made, " +
            "and confirms the final price before anything is made. No payment is taken."

        fun from(design: Design, product: CatalogProduct?, instructions: String, reference: String, appVersion: String, now: ZonedDateTime = ZonedDateTime.now(ZoneId.systemDefault())) =
            RequestDocument(
                reference = reference,
                createdAt = now,
                title = product?.name ?: design.category.displayName,
                rows = buildList {
                    add("Request reference" to reference)
                    add("Design reference" to design.reference.ifBlank { "Not saved yet" })
                    add("Design name" to design.name)
                    add("Product" to (product?.name ?: design.category.displayName))
                    add("Wood" to "${design.wood.displayName} wood")
                    add("Dimensions" to design.dimensionsFor(product, com.woodimension.app.data.model.MeasurementUnit.Centimetres))
                    add("Estimated price" to design.priceFor(product))
                    design.summaryRows().filterNot { it.first in setOf("Material", "Dimensions", "Estimated price", "Product", "Reference", "Saved") }.forEach { add(it) }
                },
                instructions = instructions.trim(),
                appVersion = appVersion,
            )
    }

    /** Subject line for the email. */
    val subject: String get() = "Manufacturing request $reference: $title"

    /** The request as plain text, for the body of the email. */
    fun asText(): String = buildString {
        appendLine("Woodimension manufacturing request")
        appendLine()
        rows.forEach { (k, v) -> appendLine("$k: $v") }
        appendLine("Customer's instructions: ${instructions.ifBlank { "None" }}")
        appendLine()
        appendLine(NOTICE)
        appendLine("The PDF with a preview of the design is attached.")
    }

    /** Draws the request onto one A4 page. */
    fun writePdf(out: OutputStream, preview: Bitmap?) {
        val width = 595; val height = 842; val margin = 48f
        val pdf = PdfDocument()
        val page = pdf.startPage(PdfDocument.PageInfo.Builder(width, height, 1).create())
        val c = page.canvas
        val ink = Color.rgb(48, 37, 30); val muted = Color.rgb(111, 99, 87); val green = Color.rgb(53, 88, 68)
        val text = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; textSize = 10.5f }
        val bold = TextPaint(text).apply { typeface = Typeface.DEFAULT_BOLD }
        var y = margin

        c.drawText("WOODIMENSION", margin, y, TextPaint(bold).apply { color = green; textSize = 11f; letterSpacing = 0.1f })
        y += 26f
        c.drawText("Manufacturing request", margin, y, TextPaint(bold).apply { textSize = 22f })
        y += 18f
        c.drawText("$reference · ${createdAt.format(com.woodimension.app.ui.common.IrishDates.dateTime)}", margin, y, TextPaint(text).apply { color = muted })
        y += 20f

        if (preview != null) {
            val box = RectF(margin, y, width - margin, y + 190f)
            c.drawRoundRect(box, 16f, 16f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(240, 231, 215) })
            val scale = minOf((box.width() - 24f) / preview.width, (box.height() - 24f) / preview.height)
            val w = preview.width * scale; val h = preview.height * scale
            c.drawBitmap(preview, null, RectF(box.centerX() - w / 2, box.centerY() - h / 2, box.centerX() + w / 2, box.centerY() + h / 2), Paint(Paint.FILTER_BITMAP_FLAG))
            y = box.bottom + 22f
        }

        val labelWidth = 150f
        fun row(label: String, value: String) {
            val layout = StaticLayout.Builder.obtain(value, 0, value.length, text, (width - margin * 2 - labelWidth).toInt())
                .setAlignment(Layout.Alignment.ALIGN_NORMAL).build()
            c.drawText(label, margin, y + 10f, TextPaint(bold).apply { color = muted })
            c.save(); c.translate(margin + labelWidth, y); layout.draw(c); c.restore()
            y += maxOf(layout.height.toFloat(), 14f) + 8f
        }
        rows.forEach { (k, v) -> row(k, v) }
        row("Your instructions", instructions.ifBlank { "None" })

        y += 10f
        val notice = StaticLayout.Builder.obtain(NOTICE, 0, NOTICE.length, TextPaint(text).apply { color = muted; textSize = 9.5f }, (width - margin * 2).toInt()).build()
        c.save(); c.translate(margin, y); notice.draw(c); c.restore()
        c.drawText("Made with Woodimension $appVersion", margin, height - margin, TextPaint(text).apply { color = muted; textSize = 8.5f })

        pdf.finishPage(page)
        pdf.writeTo(out)
        pdf.close()
    }
}
