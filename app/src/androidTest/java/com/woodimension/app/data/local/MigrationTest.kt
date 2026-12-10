package com.woodimension.app.data.local

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Runs the real migrations on a device against the exported schemas (app/schemas), and checks
 * that what people already have survives: designs, registered pieces and orders.
 */
@RunWith(AndroidJUnit4::class)
class MigrationTest {
    private val dbName = "migration-test"

    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), WoodimensionDatabase::class.java)

    @Test
    fun version3To4KeepsPiecesAndOrders() {
        helper.createDatabase(dbName, 3).apply {
            execSQL(
                "INSERT INTO registered_products (id, registration_code, product_name, category_id, model_number, wood_type_id, " +
                    "manufactured_epoch_day, registered_at, personalisation, shelf_id, is_favourite, verification_source, serial_number) " +
                    "VALUES (1, 'WDKC12345678', 'Keychain', 'keychain', 'KC-1', 'birch', NULL, 1000, 'AB', 'desk', 1, 'demo', 'WDS-2026-KC-00001')",
            )
            execSQL(
                "INSERT INTO orders (id, reference, design_id, design_json, product_name, stage, issue, submitted_at, " +
                    "estimated_collection_epoch_day, confirmed_price_cents, currency, customer_instructions, message, updated_at, " +
                    "last_synced_at, is_sample, last_seen_stage) VALUES (1, 'WDO-AAAA-BBBB', NULL, '{}', 'Keychain', 'submitted', NULL, " +
                    "2000, NULL, NULL, 'EUR', '', '', 2000, NULL, 0, NULL)",
            )
            close()
        }
        val db = helper.runMigrationsAndValidate(dbName, 4, true, WoodimensionMigrations.MIGRATION_3_4)
        db.query("SELECT registration_code, serial_number, is_favourite, care_reminder_since, care_last_done, care_done_count FROM registered_products").use {
            assertTrue(it.moveToFirst())
            assertEquals("WDKC12345678", it.getString(0))
            assertEquals("WDS-2026-KC-00001", it.getString(1))
            assertEquals(1, it.getInt(2))
            assertTrue("reminders start off", it.isNull(3))
            assertTrue(it.isNull(4))
            assertEquals(0, it.getInt(5))
        }
        db.query("SELECT reference, sent_via FROM orders").use {
            assertTrue(it.moveToFirst())
            assertEquals("WDO-AAAA-BBBB", it.getString(0))
            assertEquals("existing orders were sent through the service", "service", it.getString(1))
        }
    }

    @Test
    fun version1To4KeepsDesigns() {
        helper.createDatabase(dbName, 1).apply {
            execSQL(
                "INSERT INTO designs (id, name, category_id, wood_type_id, shape_id, text, font_id, pattern_id, depth_id, " +
                    "text_size_id, text_offset_x, text_offset_y, is_complete, created_at, updated_at) " +
                    "VALUES (7, 'My tag', 'keychain', 'birch', 'tag', 'HI', 'rounded', 'none', 'medium', 'm', 0, 0, 1, 1, 2)",
            )
            close()
        }
        val db = helper.runMigrationsAndValidate(dbName, 5, true, *WoodimensionMigrations.ALL)
        db.query("SELECT name, text, reference FROM designs WHERE id = 7").use {
            assertTrue(it.moveToFirst())
            assertEquals("My tag", it.getString(0))
            assertEquals("HI", it.getString(1))
            assertTrue("a reference was given", it.getString(2).startsWith("WDD-"))
        }
    }

    @Test
    fun version4To5KeepsOrdersAndAddsNoPickupSecretYet() {
        helper.createDatabase(dbName, 4).apply {
            execSQL(
                "INSERT INTO orders (id, reference, design_id, design_json, product_name, stage, issue, submitted_at, " +
                    "estimated_collection_epoch_day, confirmed_price_cents, currency, customer_instructions, message, updated_at, " +
                    "last_synced_at, is_sample, last_seen_stage, sent_via) VALUES (1, 'WDO-AAAA-BBBB', NULL, '{}', 'Keychain', " +
                    "'ready_for_collection', NULL, 2000, NULL, 500, 'EUR', '', '', 2000, NULL, 0, NULL, 'service')",
            )
            close()
        }
        val db = helper.runMigrationsAndValidate(dbName, 5, true, WoodimensionMigrations.MIGRATION_4_5)
        db.query("SELECT reference, stage, pickup_secret FROM orders").use {
            assertTrue(it.moveToFirst())
            assertEquals("WDO-AAAA-BBBB", it.getString(0))
            assertEquals("ready_for_collection", it.getString(1))
            assertTrue(it.isNull(2))
        }
    }

    @Test
    fun version5To6KeepsDesignsAndMakesThemSmall() {
        helper.createDatabase(dbName, 5).apply {
            execSQL(
                "INSERT INTO designs (id, name, category_id, wood_type_id, shape_id, text, font_id, pattern_id, depth_id, " +
                    "text_size_id, text_offset_x, text_offset_y, is_complete, created_at, updated_at, reference) VALUES " +
                    "(1, 'Mum', 'keychain', 'birch', 'tag', 'Mum', 'rounded', 'none', 'medium', 'medium', 0, 0, 1, 1000, 2000, 'WDD-AAAA-BBBB')",
            )
            close()
        }
        val db = helper.runMigrationsAndValidate(dbName, 6, true, WoodimensionMigrations.MIGRATION_5_6)
        db.query("SELECT name, text, reference, piece_size_id FROM designs").use {
            assertTrue(it.moveToFirst())
            assertEquals("Mum", it.getString(0))
            assertEquals("Mum", it.getString(1))
            assertEquals("WDD-AAAA-BBBB", it.getString(2))
            assertEquals("small", it.getString(3))
        }
    }

    @Test
    fun version6To7KeepsDesignsWithAPlainBack() {
        helper.createDatabase(dbName, 6).apply {
            execSQL(
                "INSERT INTO designs (id, name, category_id, wood_type_id, shape_id, text, font_id, pattern_id, depth_id, " +
                    "text_size_id, text_offset_x, text_offset_y, is_complete, created_at, updated_at, reference, piece_size_id) VALUES " +
                    "(1, 'Mum', 'keychain', 'birch', 'heart', 'Mum', 'rounded', 'none', 'medium', 'medium', 0, 0, 1, 1000, 2000, 'WDD-AAAA-BBBB', 'large')",
            )
            close()
        }
        val db = helper.runMigrationsAndValidate(dbName, 7, true, WoodimensionMigrations.MIGRATION_6_7)
        db.query("SELECT name, piece_size_id, back_custom, back_logo_side, back_content, back_text, back_picture FROM designs").use {
            assertTrue(it.moveToFirst())
            assertEquals("Mum", it.getString(0))
            assertEquals("large", it.getString(1))
            // A plain back: just the logo badge.
            assertEquals(0, it.getInt(2))
            assertEquals("left", it.getString(3))
            assertEquals("text", it.getString(4))
            assertEquals("", it.getString(5))
            assertEquals("heart", it.getString(6))
        }
    }

    @Test
    fun version7To8KeepsDesignsWithoutPhotos() {
        helper.createDatabase(dbName, 7).apply {
            execSQL(
                "INSERT INTO designs (id, name, category_id, wood_type_id, shape_id, text, font_id, pattern_id, depth_id, " +
                    "text_size_id, text_offset_x, text_offset_y, is_complete, created_at, updated_at, reference, piece_size_id, back_custom) VALUES " +
                    "(1, 'Mum', 'keychain', 'birch', 'heart', 'Mum', 'rounded', 'none', 'medium', 'medium', 0, 0, 1, 1000, 2000, 'WDD-AAAA-BBBB', 'large', 1)",
            )
            close()
        }
        val db = helper.runMigrationsAndValidate(dbName, 8, true, WoodimensionMigrations.MIGRATION_7_8)
        db.query("SELECT name, back_custom, photo, photo_size_id, back_photo FROM designs").use {
            assertTrue(it.moveToFirst())
            assertEquals("Mum", it.getString(0))
            assertEquals(1, it.getInt(1))
            assertEquals("", it.getString(2))
            assertEquals("m", it.getString(3))
            assertEquals("", it.getString(4))
        }
    }

    @Test
    fun version8To9KeepsPhotosCentred() {
        helper.createDatabase(dbName, 8).apply {
            execSQL(
                "INSERT INTO designs (id, name, category_id, wood_type_id, shape_id, text, font_id, pattern_id, depth_id, " +
                    "text_size_id, text_offset_x, text_offset_y, is_complete, created_at, updated_at, reference, photo) VALUES " +
                    "(1, 'Cat', 'name_stand', 'birch', 'plaque', '', 'rounded', 'none', 'medium', 'medium', 0, 0, 1, 1000, 2000, 'WDD-CCCC-DDDD', 'a.jpg')",
            )
            close()
        }
        val db = helper.runMigrationsAndValidate(dbName, 9, true, WoodimensionMigrations.MIGRATION_8_9)
        db.query("SELECT photo, photo_crop, back_photo_crop FROM designs").use {
            assertTrue(it.moveToFirst())
            assertEquals("a.jpg", it.getString(0))
            // Empty: centred, filling the space (PhotoCrop.Centre).
            assertEquals("", it.getString(1))
            assertEquals("", it.getString(2))
        }
    }

    @Test
    fun version9To10KeepsOrdersAsSingleDesigns() {
        helper.createDatabase(dbName, 9).apply {
            execSQL(
                "INSERT INTO orders (id, reference, design_id, design_json, product_name, stage, issue, submitted_at, " +
                    "estimated_collection_epoch_day, confirmed_price_cents, currency, customer_instructions, message, updated_at, " +
                    "last_synced_at, is_sample, last_seen_stage, sent_via, pickup_secret) VALUES " +
                    "(1, 'WDO-AAAA-BBBB', NULL, '{}', 'Keychain: Mum', 'submitted', NULL, 1000, NULL, NULL, 'EUR', '', '', 2000, NULL, 0, NULL, 'service', NULL)",
            )
            close()
        }
        val db = helper.runMigrationsAndValidate(dbName, 10, true, WoodimensionMigrations.MIGRATION_9_10)
        db.query("SELECT reference, items_json FROM orders").use {
            assertTrue(it.moveToFirst())
            assertEquals("WDO-AAAA-BBBB", it.getString(0))
            assertEquals("", it.getString(1))
        }
    }
}
