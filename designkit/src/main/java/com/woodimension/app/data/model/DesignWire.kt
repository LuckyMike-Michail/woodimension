package com.woodimension.app.data.model

import org.json.JSONObject
import java.time.Instant

/**
 * A design as JSON (the wire format the customer app sends with a request and keeps in backups), read the same way
 * by Woodimension Studio.
 */
object DesignWire {
    fun toJson(d: Design): JSONObject = JSONObject().apply {
        put("reference", d.reference)
        put("name", d.name)
        put("product", d.category.id)
        put("wood", d.wood.id)
        put("shape", d.shape.id)
        // Keychains only: Small, Medium or Large. Missing (designs from before sizes) reads as Small.
        if (d.category == ProductCategory.Keychain) put("pieceSize", d.size.id)
        put("pattern", d.pattern.id)
        put(
            "engraving",
            JSONObject().apply {
                put("text", d.text)
                put("font", d.font.id)
                put("size", d.textSize.id)
                put("depth", d.depth.id)
                put("offsetX", d.textOffsetX.toDouble())
                put("offsetY", d.textOffsetY.toDouble())
            },
        )
        put("complete", d.isComplete)
        put("updatedAt", d.updatedAt.toString())
    }

    fun fromJson(o: JSONObject, localId: Long = 0): Design {
        val engraving = o.optJSONObject("engraving") ?: JSONObject()
        return Design(
            id = localId,
            reference = o.optString("reference"),
            name = o.optString("name", "Design"),
            category = ProductCategory.fromId(o.optString("product")) ?: ProductCategory.Keychain,
            wood = WoodType.fromId(o.optString("wood")),
            shape = DesignShape.fromId(o.optString("shape")),
            size = KeychainSize.fromId(o.optString("pieceSize")),
            pattern = DecorativePattern.fromId(o.optString("pattern")),
            text = engraving.optString("text"),
            font = EngravingFont.fromId(engraving.optString("font")),
            textSize = TextSize.fromId(engraving.optString("size")),
            depth = EngravingDepth.fromId(engraving.optString("depth")),
            textOffsetX = engraving.optDouble("offsetX", 0.0).toFloat(),
            textOffsetY = engraving.optDouble("offsetY", 0.0).toFloat(),
            isComplete = o.optBoolean("complete"),
            updatedAt = runCatching { Instant.parse(o.optString("updatedAt")) }.getOrDefault(Instant.EPOCH),
        )
    }
}
