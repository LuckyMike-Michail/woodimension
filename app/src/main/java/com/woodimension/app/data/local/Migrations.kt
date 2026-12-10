package com.woodimension.app.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.woodimension.app.data.model.DesignReference

/**
 * Every database schema change, in order. Room runs the ones it needs when an existing
 * install is updated, so people keep their collection, designs and badges.
 *
 * How to change the database safely:
 * 1. Change the entities and bump `version` in [WoodimensionDatabase] (e.g. 2 -> 3).
 * 2. Build once. Room exports the new schema to `app/schemas/.../3.json`; commit it next
 *    to the others. Those files are the record of what each version looked like.
 * 3. Add a migration below and list it in [ALL].
 *
 * There is deliberately no destructive fallback: a missing migration fails loudly during
 * testing instead of silently wiping someone's collection after an update.
 */
object WoodimensionMigrations {

    /**
     * Version 2 (app 0.2.0): every design gets a local reference ("WDD-7F3K-92QD").
     * Existing designs are given one here, so nobody's saved designs are lost or left without.
     */
    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE designs ADD COLUMN reference TEXT NOT NULL DEFAULT ''")
            val used = mutableSetOf<String>()
            val ids = mutableListOf<Long>()
            db.query("SELECT id FROM designs").use { cursor ->
                while (cursor.moveToNext()) ids += cursor.getLong(0)
            }
            ids.forEach { id ->
                var reference: String
                do reference = DesignReference.generate() while (!used.add(reference))
                db.execSQL("UPDATE designs SET reference = ? WHERE id = ?", arrayOf<Any>(reference, id))
            }
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_designs_reference` ON `designs` (`reference`)")
        }
    }

    /**
     * Version 3 (app 0.2.5): public serial numbers on registered products, and a local cache of
     * manufacturing requests and orders with their production history. Nothing existing changes.
     */
    val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE registered_products ADD COLUMN serial_number TEXT NOT NULL DEFAULT ''")
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `orders` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`reference` TEXT NOT NULL, `design_id` INTEGER, `design_json` TEXT NOT NULL, `product_name` TEXT NOT NULL, " +
                    "`stage` TEXT NOT NULL, `issue` TEXT, `submitted_at` INTEGER NOT NULL, `estimated_collection_epoch_day` INTEGER, " +
                    "`confirmed_price_cents` INTEGER, `currency` TEXT NOT NULL, `customer_instructions` TEXT NOT NULL, " +
                    "`message` TEXT NOT NULL, `updated_at` INTEGER NOT NULL, `last_synced_at` INTEGER, `is_sample` INTEGER NOT NULL, " +
                    "`last_seen_stage` TEXT)",
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_orders_reference` ON `orders` (`reference`)")
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `production_events` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`order_id` INTEGER NOT NULL, `stage` TEXT, `issue` TEXT, `at` INTEGER NOT NULL, `message` TEXT NOT NULL, " +
                    "FOREIGN KEY(`order_id`) REFERENCES `orders`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_production_events_order_id` ON `production_events` (`order_id`)")
        }
    }

    /**
     * Version 4 (Phase 1): care reminders on registered products, and how a request was sent
     * (by email or saved as a PDF while Woodimension's online service isn't set up).
     * Existing rows keep everything: reminders start off, and existing orders were sent "service".
     */
    val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE registered_products ADD COLUMN care_reminder_since INTEGER")
            db.execSQL("ALTER TABLE registered_products ADD COLUMN care_last_done INTEGER")
            db.execSQL("ALTER TABLE registered_products ADD COLUMN care_last_notified INTEGER")
            db.execSQL("ALTER TABLE registered_products ADD COLUMN care_done_count INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE orders ADD COLUMN sent_via TEXT NOT NULL DEFAULT 'service'")
        }
    }

    /**
     * Version 5 (pickup confirmation): the one-time pickup secret an order gets when it's ready to collect. Existing
     * orders have none until the next refresh brings it.
     */
    val MIGRATION_4_5 = object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE orders ADD COLUMN pickup_secret TEXT")
        }
    }

    /**
     * Version 6 (app 1.2.0): keychains get a real size. Designs saved before are Small, the size closest to what they
     * were drawn at (about 60 mm), so nothing about them changes.
     */
    val MIGRATION_5_6 = object : Migration(5, 6) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE designs ADD COLUMN piece_size_id TEXT NOT NULL DEFAULT 'small'")
        }
    }

    /**
     * Version 7 (app 1.2.0): keychain backs. Every design starts with a plain back (just the logo badge). Kept apart
     * from version 6 because test builds already ran with version 6.
     */
    val MIGRATION_6_7 = object : Migration(6, 7) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE designs ADD COLUMN back_custom INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE designs ADD COLUMN back_logo_side TEXT NOT NULL DEFAULT 'left'")
            db.execSQL("ALTER TABLE designs ADD COLUMN back_content TEXT NOT NULL DEFAULT 'text'")
            db.execSQL("ALTER TABLE designs ADD COLUMN back_text TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE designs ADD COLUMN back_font_id TEXT NOT NULL DEFAULT 'rounded'")
            db.execSQL("ALTER TABLE designs ADD COLUMN back_text_size_id TEXT NOT NULL DEFAULT 'medium'")
            db.execSQL("ALTER TABLE designs ADD COLUMN back_picture TEXT NOT NULL DEFAULT 'heart'")
        }
    }

    /**
     * Version 8 (app 1.5.0): the customer's own photos on a design, kept as files on the phone (only their names are
     * stored here; nothing is uploaded).
     */
    val MIGRATION_7_8 = object : Migration(7, 8) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE designs ADD COLUMN photo TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE designs ADD COLUMN photo_size_id TEXT NOT NULL DEFAULT 'm'")
            db.execSQL("ALTER TABLE designs ADD COLUMN back_photo TEXT NOT NULL DEFAULT ''")
        }
    }

    /**
     * Version 9 (app 1.5.0): how each photo is cropped into its space. Kept apart from version 8 because test builds
     * already ran with version 8.
     */
    val MIGRATION_8_9 = object : Migration(8, 9) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE designs ADD COLUMN photo_crop TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE designs ADD COLUMN back_photo_crop TEXT NOT NULL DEFAULT ''")
        }
    }

    /** Version 10 (app 1.6.0): a request can hold several pieces (a basket). */
    val MIGRATION_9_10 = object : Migration(9, 10) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE orders ADD COLUMN items_json TEXT NOT NULL DEFAULT ''")
        }
    }

    val ALL: Array<Migration> = arrayOf(
        MIGRATION_1_2,
        MIGRATION_2_3,
        MIGRATION_3_4,
        MIGRATION_4_5,
        MIGRATION_5_6,
        MIGRATION_6_7,
        MIGRATION_7_8,
        MIGRATION_8_9,
        MIGRATION_9_10,
    )
}
