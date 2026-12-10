package com.woodimension.app.data.repository

import com.woodimension.app.data.local.DesignDao
import com.woodimension.app.data.local.DesignEntity
import com.woodimension.app.data.model.AchievementId
import com.woodimension.app.data.model.DecorativePattern
import com.woodimension.app.data.model.Design
import com.woodimension.app.data.model.DesignReference
import com.woodimension.app.data.model.DesignShape
import com.woodimension.app.data.model.EngravingDepth
import com.woodimension.app.data.model.EngravingFont
import com.woodimension.app.data.model.KeychainSize
import com.woodimension.app.data.model.ProductCategory
import com.woodimension.app.data.model.TextSize
import com.woodimension.app.data.model.WoodType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.map
import java.time.Instant

/**
 * Creative Studio designs, saved on this device (Room). Saving a design is not an order:
 * see [DesignSubmissionService] for the separate, future path to Woodimension.
 */
class DesignRepository(
    private val dao: DesignDao,
    private val achievements: AchievementRepository,
) {
    val designs: Flow<List<Design>> = dao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun get(id: Long): Design? = dao.getById(id)?.toDomain()

    /** Saves the design and returns it with its database id, reference and updated timestamp. */
    suspend fun save(design: Design): Design {
        val now = Instant.now()
        val reference = design.reference.takeIf { DesignReference.isValid(it) } ?: newReference()
        val toSave = design.copy(
            updatedAt = now,
            createdAt = if (design.isSaved) design.createdAt else now,
            reference = reference,
        )
        val id = dao.save(toSave.toEntity())
        achievements.unlock(AchievementId.CreativeMind)
        if (toSave.isComplete) achievements.unlock(AchievementId.Designer)
        return toSave.copy(id = id)
    }

    /** Renames a saved design. Returns false if it no longer exists. */
    suspend fun rename(id: Long, name: String): Boolean {
        val clean = name.trim().take(Design.MAX_NAME_LENGTH)
        if (clean.isEmpty()) return false
        return dao.rename(id, clean, Instant.now().toEpochMilli()) > 0
    }

    /**
     * Saves a copy of a design as a new design with its own reference. Returns the copy, or
     * null if the original no longer exists.
     */
    suspend fun duplicate(id: Long): Design? {
        val original = get(id) ?: return null
        val copy = original.copy(
            id = 0,
            name = copyName(original.name),
            reference = "",
            createdAt = Instant.now(),
        )
        return save(copy)
    }

    suspend fun delete(id: Long) = dao.delete(id)

    private val _resets = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /** Emits when all designs are cleared (Reset demo data), so Studio can start over. */
    val resets: SharedFlow<Unit> = _resets.asSharedFlow()

    suspend fun clear() {
        dao.clear()
        _resets.tryEmit(Unit)
    }

    /** A reference no other design on this device uses (the database also enforces this). */
    private suspend fun newReference(): String {
        while (true) {
            val candidate = DesignReference.generate()
            if (!dao.referenceExists(candidate)) return candidate
        }
    }

    companion object {
        /** "Birthday tag" becomes "Birthday tag (copy)", kept within the name length limit. */
        fun copyName(name: String): String {
            val suffix = " (copy)"
            return name.trim().take(Design.MAX_NAME_LENGTH - suffix.length).trimEnd() + suffix
        }
    }
}

private fun Design.toEntity() = DesignEntity(
    id = id,
    name = name,
    categoryId = category.id,
    woodTypeId = wood.id,
    shapeId = shape.id,
    text = text,
    fontId = font.id,
    patternId = pattern.id,
    depthId = depth.id,
    textSizeId = textSize.id,
    textOffsetX = textOffsetX,
    textOffsetY = textOffsetY,
    isComplete = isComplete,
    createdAt = createdAt.toEpochMilli(),
    updatedAt = updatedAt.toEpochMilli(),
    reference = reference,
    pieceSizeId = size.id,
    backCustom = backCustom,
    backLogoSide = backLogoSide.id,
    backContent = backContent.id,
    backText = backText,
    backFontId = backFont.id,
    backTextSizeId = backTextSize.id,
    backPicture = backPicture,
    photo = photo, photoSizeId = photoSize.id, backPhoto = backPhoto, photoCrop = photoCrop.id, backPhotoCrop = backPhotoCrop.id,
)

private fun DesignEntity.toDomain() = Design(
    id = id,
    name = name,
    category = ProductCategory.fromId(categoryId) ?: ProductCategory.Keychain,
    wood = WoodType.fromId(woodTypeId),
    shape = DesignShape.fromId(shapeId),
    text = text,
    font = EngravingFont.fromId(fontId),
    pattern = DecorativePattern.fromId(patternId),
    depth = EngravingDepth.fromId(depthId),
    textSize = TextSize.fromId(textSizeId),
    textOffsetX = textOffsetX,
    textOffsetY = textOffsetY,
    isComplete = isComplete,
    createdAt = Instant.ofEpochMilli(createdAt),
    updatedAt = Instant.ofEpochMilli(updatedAt),
    reference = reference,
    size = KeychainSize.fromId(pieceSizeId),
    backCustom = backCustom,
    backLogoSide = com.woodimension.app.data.model.LogoSide.fromId(backLogoSide),
    backContent = com.woodimension.app.data.model.BackContent.fromId(backContent),
    backText = backText,
    backFont = EngravingFont.fromId(backFontId),
    backTextSize = TextSize.fromId(backTextSizeId),
    backPicture = backPicture,
    photo = photo, photoSize = com.woodimension.app.data.model.PhotoSize.fromId(photoSizeId), backPhoto = backPhoto,
    photoCrop = com.woodimension.app.data.model.PhotoCrop.fromId(photoCrop), backPhotoCrop = com.woodimension.app.data.model.PhotoCrop.fromId(backPhotoCrop),
)
