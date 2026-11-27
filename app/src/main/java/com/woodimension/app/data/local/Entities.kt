package com.woodimension.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A registered product. The unique index on [registrationCode] prevents the same
 * certificate being registered twice on this device.
 */
@Entity(
    tableName = "registered_products",
    indices = [Index(value = ["registration_code"], unique = true)],
)
data class RegisteredProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "registration_code") val registrationCode: String,
    @ColumnInfo(name = "product_name") val productName: String,
    @ColumnInfo(name = "category_id") val categoryId: String,
    @ColumnInfo(name = "model_number") val modelNumber: String,
    @ColumnInfo(name = "wood_type_id") val woodTypeId: String,
    @ColumnInfo(name = "manufactured_epoch_day") val manufacturedEpochDay: Long?,
    @ColumnInfo(name = "registered_at") val registeredAt: Long,
    @ColumnInfo(name = "personalisation") val personalisation: String,
    @ColumnInfo(name = "shelf_id") val shelfId: String?,
    @ColumnInfo(name = "is_favourite") val isFavourite: Boolean,
    @ColumnInfo(name = "verification_source") val verificationSource: String,
)

@Entity(
    tableName = "designs",
    indices = [Index(value = ["reference"], unique = true)],
)
data class DesignEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "category_id") val categoryId: String,
    @ColumnInfo(name = "wood_type_id") val woodTypeId: String,
    @ColumnInfo(name = "shape_id") val shapeId: String,
    @ColumnInfo(name = "text") val text: String,
    @ColumnInfo(name = "font_id") val fontId: String,
    @ColumnInfo(name = "pattern_id") val patternId: String,
    @ColumnInfo(name = "depth_id") val depthId: String,
    @ColumnInfo(name = "text_size_id") val textSizeId: String,
    @ColumnInfo(name = "text_offset_x") val textOffsetX: Float,
    @ColumnInfo(name = "text_offset_y") val textOffsetY: Float,
    @ColumnInfo(name = "is_complete") val isComplete: Boolean,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    /** Local design reference (added in database version 2; see WoodimensionMigrations). */
    @ColumnInfo(name = "reference") val reference: String,
)

@Entity(tableName = "achievement_progress")
data class AchievementProgressEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "progress") val progress: Int,
    @ColumnInfo(name = "unlocked_at") val unlockedAt: Long?,
)
