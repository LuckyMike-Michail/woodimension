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
        // Keychains with a personalised back (+€2). Plain backs (just the logo badge) send nothing.
        if (d.category == ProductCategory.Keychain && d.backCustom) {
            put(
                "back",
                JSONObject().apply {
                    put("logoSide", d.backLogoSide.id)
                    // A back set to Photo without a photo chosen engraves nothing opposite the logo: sent as empty text.
                    put("content", if (d.backContent == BackContent.Photo && !d.hasBackPhoto) BackContent.Text.id else d.backContent.id)
                    put("text", d.backText)
                    put("font", d.backFont.id)
                    put("size", d.backTextSize.id)
                    put("picture", d.backPicture)
                },
            )
        }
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
                // Only THAT there is a photo, and how big: the photo itself never leaves the phone this way.
                if (d.hasPhoto) put("photo", d.photoSize.id)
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
            backCustom = o.optJSONObject("back") != null,
            backLogoSide = LogoSide.fromId(o.optJSONObject("back")?.optString("logoSide")),
            backContent = BackContent.fromId(o.optJSONObject("back")?.optString("content")),
            backText = o.optJSONObject("back")?.optString("text").orEmpty(),
            backFont = EngravingFont.fromId(o.optJSONObject("back")?.optString("font").orEmpty()),
            backTextSize = TextSize.fromId(o.optJSONObject("back")?.optString("size").orEmpty()),
            backPicture = o.optJSONObject("back")?.optString("picture")?.ifEmpty { null } ?: "heart",
            pattern = DecorativePattern.fromId(o.optString("pattern")),
            text = engraving.optString("text"),
            font = EngravingFont.fromId(engraving.optString("font")),
            textSize = TextSize.fromId(engraving.optString("size")),
            depth = EngravingDepth.fromId(engraving.optString("depth")),
            textOffsetX = engraving.optDouble("offsetX", 0.0).toFloat(),
            textOffsetY = engraving.optDouble("offsetY", 0.0).toFloat(),
            photo = if (engraving.has("photo")) Design.PHOTO_SENT_SEPARATELY else "",
            photoSize = PhotoSize.fromId(engraving.optString("photo")),
            backPhoto = if (o.optJSONObject("back")?.optString("content") == BackContent.Photo.id) Design.PHOTO_SENT_SEPARATELY else "",
            isComplete = o.optBoolean("complete"),
            updatedAt = runCatching { Instant.parse(o.optString("updatedAt")) }.getOrDefault(Instant.EPOCH),
        )
    }
}
