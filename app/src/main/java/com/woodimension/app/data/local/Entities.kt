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
    /** Public serial number (database version 3). Empty for products registered earlier. */
    @ColumnInfo(name = "serial_number") val serialNumber: String = "",
    /** When care reminders were switched on for this piece (version 4); null = off. */
    @ColumnInfo(name = "care_reminder_since") val careReminderSince: Long? = null,
    /** When the person last marked this piece's care as done (version 4). */
    @ColumnInfo(name = "care_last_done") val careLastDone: Long? = null,
    /** When a reminder was last sent for this piece, so one is never repeated early (version 4). */
    @ColumnInfo(name = "care_last_notified") val careLastNotified: Long? = null,
    /** How many times care was marked as done for this piece (version 4); counts toward Wood Care Expert. */
    @ColumnInfo(name = "care_done_count", defaultValue = "0") val careDoneCount: Int = 0,
)

/**
 * A manufacturing request or order, cached from Woodimension's ordering service so it can be
 * read offline (database version 3). The server is the source of truth: these rows are only
 * ever replaced with what the server last sent, never advanced by the app.
 */
@Entity(
    tableName = "orders",
    indices = [Index(value = ["reference"], unique = true)],
)
data class OrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "reference") val reference: String,
    @ColumnInfo(name = "design_id") val designId: Long?,
    /** The design as submitted, as portable JSON (DesignSpecExporter format). */
    @ColumnInfo(name = "design_json") val designJson: String,
    @ColumnInfo(name = "product_name") val productName: String,
    @ColumnInfo(name = "stage") val stage: String,
    @ColumnInfo(name = "issue") val issue: String?,
    @ColumnInfo(name = "submitted_at") val submittedAt: Long,
    @ColumnInfo(name = "estimated_collection_epoch_day") val estimatedCollectionEpochDay: Long?,
    @ColumnInfo(name = "confirmed_price_cents") val confirmedPriceCents: Long?,
    @ColumnInfo(name = "currency") val currency: String,
    @ColumnInfo(name = "customer_instructions") val customerInstructions: String,
    @ColumnInfo(name = "message") val message: String,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    @ColumnInfo(name = "last_synced_at") val lastSyncedAt: Long?,
    @ColumnInfo(name = "is_sample") val isSample: Boolean,
    @ColumnInfo(name = "last_seen_stage") val lastSeenStage: String?,
    /** How the request reached Woodimension (version 4): "service", "email" or "pdf". */
    @ColumnInfo(name = "sent_via", defaultValue = "'service'") val sentVia: String = "service",
    /** The one-time pickup secret for the QR code (version 5); null until the order is ready to collect. */
    @ColumnInfo(name = "pickup_secret") val pickupSecret: String? = null,
    /** A basket's pieces as JSON (version 10, RequestPieces); empty for one design. */
    @ColumnInfo(name = "items_json", defaultValue = "") val itemsJson: String = "",
)

/** One step in an order's history, as reported by the server. */
@Entity(
    tableName = "production_events",
    foreignKeys = [
        androidx.room.ForeignKey(
            entity = OrderEntity::class,
            parentColumns = ["id"],
            childColumns = ["order_id"],
            onDelete = androidx.room.ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["order_id"])],
)
data class ProductionEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "order_id") val orderId: Long,
    @ColumnInfo(name = "stage") val stage: String?,
    @ColumnInfo(name = "issue") val issue: String?,
    @ColumnInfo(name = "at") val at: Long,
    @ColumnInfo(name = "message") val message: String,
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
    /** Keychain size, small/medium/large (added in version 6; older designs are small). */
    @ColumnInfo(name = "piece_size_id", defaultValue = "small") val pieceSizeId: String = "small",
    /** Keychain backs (version 7): a personalised back, and what's on it. */
    @ColumnInfo(name = "back_custom", defaultValue = "0") val backCustom: Boolean = false,
    @ColumnInfo(name = "back_logo_side", defaultValue = "left") val backLogoSide: String = "left",
    @ColumnInfo(name = "back_content", defaultValue = "text") val backContent: String = "text",
    @ColumnInfo(name = "back_text", defaultValue = "") val backText: String = "",
    @ColumnInfo(name = "back_font_id", defaultValue = "rounded") val backFontId: String = "rounded",
    @ColumnInfo(name = "back_text_size_id", defaultValue = "medium") val backTextSizeId: String = "medium",
    @ColumnInfo(name = "back_picture", defaultValue = "heart") val backPicture: String = "heart",
    /** The customer's photos (version 8): names of files kept on this phone only (DesignPhotos), never uploaded. */
    @ColumnInfo(name = "photo", defaultValue = "") val photo: String = "",
    @ColumnInfo(name = "photo_size_id", defaultValue = "m") val photoSizeId: String = "m",
    @ColumnInfo(name = "back_photo", defaultValue = "") val backPhoto: String = "",
    /** How each photo is cropped into its space (version 9): "x,y,zoom" (PhotoCrop); empty is centred, filling it. */
    @ColumnInfo(name = "photo_crop", defaultValue = "") val photoCrop: String = "",
    @ColumnInfo(name = "back_photo_crop", defaultValue = "") val backPhotoCrop: String = "",
)

@Entity(tableName = "achievement_progress")
data class AchievementProgressEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "progress") val progress: Int,
    @ColumnInfo(name = "unlocked_at") val unlockedAt: Long?,
)
