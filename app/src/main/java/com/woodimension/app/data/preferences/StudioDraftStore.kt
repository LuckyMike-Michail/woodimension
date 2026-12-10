package com.woodimension.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.woodimension.app.data.model.DecorativePattern
import com.woodimension.app.data.model.Design
import com.woodimension.app.data.model.DesignShape
import com.woodimension.app.data.model.EngravingDepth
import com.woodimension.app.data.model.EngravingFont
import com.woodimension.app.data.model.ProductCategory
import com.woodimension.app.data.model.TextSize
import com.woodimension.app.data.model.WoodType
import kotlinx.coroutines.flow.first
import org.json.JSONObject
import java.io.IOException
import java.time.Instant

private val Context.studioDraftDataStore: DataStore<Preferences> by preferencesDataStore(name = "studio_draft")

/**
 * Holds the one Creative Studio design with unsaved changes, so work survives leaving Studio,
 * opening Studio from elsewhere, or the app being closed. Stored on this device only, and
 * cleared once the design is saved or discarded.
 */
class StudioDraftStore(context: Context) {
    private val store = context.studioDraftDataStore
    private val key = stringPreferencesKey("draft")

    suspend fun load(): Design? {
        val json = try {
            store.data.first()[key]
        } catch (e: IOException) {
            null
        } ?: return null
        return runCatching { fromJson(JSONObject(json)) }.getOrNull()
    }

    suspend fun save(design: Design) {
        store.edit { it[key] = toJson(design).toString() }
    }

    suspend fun clear() {
        store.edit { it.remove(key) }
    }

    /** The draft as JSON (everything about the design; its photos stay files on this phone). */
    companion object {
    internal fun toJson(d: Design) = JSONObject().apply {
        put("id", d.id)
        put("name", d.name)
        put("category", d.category.id)
        put("wood", d.wood.id)
        put("shape", d.shape.id)
        put("text", d.text)
        put("font", d.font.id)
        put("pattern", d.pattern.id)
        put("depth", d.depth.id)
        put("textSize", d.textSize.id)
        put("offsetX", d.textOffsetX.toDouble())
        put("offsetY", d.textOffsetY.toDouble())
        put("complete", d.isComplete)
        put("createdAt", d.createdAt.toEpochMilli())
        put("updatedAt", d.updatedAt.toEpochMilli())
        put("reference", d.reference)
        // The photos stay files on this phone; the draft only keeps their names.
        put("photo", d.photo); put("photoSize", d.photoSize.id); put("backPhoto", d.backPhoto)
        put("photoCrop", d.photoCrop.id); put("backPhotoCrop", d.backPhotoCrop.id)
        // Keychain size and personalised back (these were missing, so a picked-up draft lost them).
        put("pieceSize", d.size.id); put("backCustom", d.backCustom); put("backLogoSide", d.backLogoSide.id)
        put("backContent", d.backContent.id); put("backText", d.backText); put("backFont", d.backFont.id)
        put("backTextSize", d.backTextSize.id); put("backPicture", d.backPicture)
    }

    internal fun fromJson(o: JSONObject) = Design(
        id = o.getLong("id"),
        name = o.getString("name"),
        category = ProductCategory.fromId(o.getString("category")) ?: ProductCategory.Keychain,
        wood = WoodType.fromId(o.getString("wood")),
        shape = DesignShape.fromId(o.getString("shape")),
        text = o.getString("text"),
        font = EngravingFont.fromId(o.getString("font")),
        pattern = DecorativePattern.fromId(o.getString("pattern")),
        depth = EngravingDepth.fromId(o.getString("depth")),
        textSize = TextSize.fromId(o.getString("textSize")),
        textOffsetX = o.getDouble("offsetX").toFloat(),
        textOffsetY = o.getDouble("offsetY").toFloat(),
        isComplete = o.getBoolean("complete"),
        createdAt = Instant.ofEpochMilli(o.getLong("createdAt")),
        updatedAt = Instant.ofEpochMilli(o.getLong("updatedAt")),
        // Drafts saved by 0.1.x have no reference; it's given when the design is saved.
        reference = o.optString("reference", ""),
        photo = o.optString("photo"),
        photoSize = com.woodimension.app.data.model.PhotoSize.fromId(o.optString("photoSize")),
        backPhoto = o.optString("backPhoto"),
        photoCrop = com.woodimension.app.data.model.PhotoCrop.fromId(o.optString("photoCrop")),
        backPhotoCrop = com.woodimension.app.data.model.PhotoCrop.fromId(o.optString("backPhotoCrop")),
        size = com.woodimension.app.data.model.KeychainSize.fromId(o.optString("pieceSize").ifEmpty { null }),
        backCustom = o.optBoolean("backCustom", false),
        backLogoSide = com.woodimension.app.data.model.LogoSide.fromId(o.optString("backLogoSide")),
        backContent = com.woodimension.app.data.model.BackContent.fromId(o.optString("backContent")),
        backText = o.optString("backText"),
        backFont = EngravingFont.fromId(o.optString("backFont")),
        backTextSize = TextSize.fromId(o.optString("backTextSize")),
        backPicture = o.optString("backPicture").ifEmpty { "heart" },
    )
    }
}
