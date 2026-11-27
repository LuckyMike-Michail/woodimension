package com.woodimension.app.data.local

import androidx.room.migration.Migration

/**
 * Every database schema change, in order. Room runs the ones it needs when an existing
 * install is updated, so people keep their collection, designs and badges.
 *
 * How to change the database safely:
 * 1. Change the entities and bump `version` in [WoodimensionDatabase] (e.g. 1 -> 2).
 * 2. Build once. Room exports the new schema to `app/schemas/.../2.json`; commit it next
 *    to `1.json`. Those files are the record of what each version looked like.
 * 3. Add a migration below, for example:
 *
 *        val MIGRATION_1_2 = object : Migration(1, 2) {
 *            override fun migrate(db: SupportSQLiteDatabase) {
 *                db.execSQL("ALTER TABLE designs ADD COLUMN notes TEXT NOT NULL DEFAULT ''")
 *            }
 *        }
 *
 *    and list it in [ALL].
 *
 * There is deliberately no destructive fallback: a missing migration fails loudly during
 * testing instead of silently wiping someone's collection after an update.
 */
object WoodimensionMigrations {
    val ALL: Array<Migration> = arrayOf(
        // MIGRATION_1_2,
    )
}
