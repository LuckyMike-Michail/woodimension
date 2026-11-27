package com.woodimension.app.ui.studio

import android.content.Context
import android.content.Intent
import com.woodimension.app.data.model.Design
import org.json.JSONObject

/**
 * Exports a design specification as shareable text (human-readable summary + JSON).
 * This is a specification only: it does not place an order.
 */
object DesignSpecExporter {

    fun toJson(design: Design): String = JSONObject().apply {
        put("format", "woodimension.design-spec")
        // Version 2 adds the local design reference.
        put("version", 2)
        put("reference", design.reference)
        put("name", design.name)
        put("product", design.category.id)
        put("wood", design.wood.id)
        put("shape", design.shape.id)
        put("pattern", design.pattern.id)
        put(
            "engraving",
            JSONObject().apply {
                put("text", design.text)
                put("font", design.font.id)
                put("size", design.textSize.id)
                put("depth", design.depth.id)
                put("offsetX", design.textOffsetX.toDouble())
                put("offsetY", design.textOffsetY.toDouble())
            },
        )
        put("complete", design.isComplete)
        put("updatedAt", design.updatedAt.toString())
    }.toString(2)

    fun toSummary(design: Design): String = buildString {
        appendLine("Woodimension design: ${design.name}")
        if (design.reference.isNotBlank()) appendLine("Reference: ${design.reference}")
        appendLine("Product: ${design.category.displayName}")
        appendLine("Shape: ${design.shape.displayName}")
        appendLine("Wood: ${design.wood.displayName}")
        appendLine("Text: ${design.text.ifBlank { "(none)" }}")
        appendLine("Font: ${design.font.displayName}, size ${design.textSize.label}, ${design.depth.displayName.lowercase()} engraving")
        appendLine("Pattern: ${design.pattern.displayName}")
        appendLine()
        append("Specification only. Not an order: nothing has been sent to Woodimension.")
    }

    fun share(context: Context, design: Design) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Woodimension design: ${design.name}")
            putExtra(Intent.EXTRA_TEXT, toSummary(design) + "\n\n" + toJson(design))
        }
        context.startActivity(Intent.createChooser(send, "Export design specification"))
    }
}
