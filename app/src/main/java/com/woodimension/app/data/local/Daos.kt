package com.woodimension.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RegisteredProductDao {
    @Query("SELECT * FROM registered_products ORDER BY registered_at DESC")
    fun observeAll(): Flow<List<RegisteredProductEntity>>

    @Query("SELECT * FROM registered_products WHERE id = :id")
    fun observeById(id: Long): Flow<RegisteredProductEntity?>

    @Query("SELECT EXISTS(SELECT 1 FROM registered_products WHERE registration_code = :code)")
    suspend fun exists(code: String): Boolean

    /** Throws SQLiteConstraintException if the code is already registered. */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: RegisteredProductEntity): Long

    @Query("UPDATE registered_products SET shelf_id = :shelfId WHERE id = :id")
    suspend fun updateShelf(id: Long, shelfId: String?)

    @Query("UPDATE registered_products SET is_favourite = :favourite WHERE id = :id")
    suspend fun updateFavourite(id: Long, favourite: Boolean)

    /** Flips the favourite flag in the database itself, so rapid taps can't race each other. */
    @Query("UPDATE registered_products SET is_favourite = NOT is_favourite WHERE id = :id")
    suspend fun toggleFavourite(id: Long)

    @Query("SELECT COUNT(*) FROM registered_products WHERE shelf_id IS NOT NULL OR is_favourite = 1")
    suspend fun countOrganised(): Int

    @Query("DELETE FROM registered_products WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM registered_products")
    suspend fun clear()
}

@Dao
interface DesignDao {
    @Query("SELECT * FROM designs ORDER BY updated_at DESC")
    fun observeAll(): Flow<List<DesignEntity>>

    @Query("SELECT * FROM designs WHERE id = :id")
    suspend fun getById(id: Long): DesignEntity?

    /** Inserts a new design or replaces an existing one with the same id. Returns the row id. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(entity: DesignEntity): Long

    @Query("SELECT EXISTS(SELECT 1 FROM designs WHERE reference = :reference)")
    suspend fun referenceExists(reference: String): Boolean

    /** Renames without touching anything else. Returns the number of rows changed. */
    @Query("UPDATE designs SET name = :name, updated_at = :updatedAt WHERE id = :id")
    suspend fun rename(id: Long, name: String, updatedAt: Long): Int

    @Query("DELETE FROM designs WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM designs")
    suspend fun clear()
}

@Dao
interface AchievementDao {
    @Query("SELECT * FROM achievement_progress")
    fun observeAll(): Flow<List<AchievementProgressEntity>>

    @Query("SELECT * FROM achievement_progress WHERE id = :id")
    suspend fun get(id: String): AchievementProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: AchievementProgressEntity)

    @Query("DELETE FROM achievement_progress")
    suspend fun clear()
}
