package com.woodimension.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        RegisteredProductEntity::class,
        DesignEntity::class,
        AchievementProgressEntity::class,
    ],
    version = 2,
    // Each version's schema is exported to app/schemas (see room.schemaLocation in
    // app/build.gradle.kts). Commit those files; see WoodimensionMigrations before changing this.
    exportSchema = true,
)
abstract class WoodimensionDatabase : RoomDatabase() {
    abstract fun registeredProductDao(): RegisteredProductDao
    abstract fun designDao(): DesignDao
    abstract fun achievementDao(): AchievementDao

    companion object {
        fun build(context: Context): WoodimensionDatabase =
            Room.databaseBuilder(context, WoodimensionDatabase::class.java, "woodimension.db")
                .addMigrations(*WoodimensionMigrations.ALL)
                .build()
    }
}
