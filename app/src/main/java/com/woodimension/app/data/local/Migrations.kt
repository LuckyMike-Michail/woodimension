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

    val ALL: Array<Migration> = arrayOf(
        MIGRATION_1_2,
    )
}
