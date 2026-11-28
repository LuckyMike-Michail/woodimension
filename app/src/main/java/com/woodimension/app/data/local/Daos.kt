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
abstract class OrderDao {
    @Query("SELECT * FROM orders ORDER BY submitted_at DESC")
    abstract fun observeAll(): Flow<List<OrderEntity>>

    @Query("SELECT * FROM orders WHERE id = :id")
    abstract fun observeById(id: Long): Flow<OrderEntity?>

    @Query("SELECT * FROM production_events ORDER BY at ASC")
    abstract fun observeAllEvents(): Flow<List<ProductionEventEntity>>

    @Query("SELECT * FROM production_events WHERE order_id = :orderId ORDER BY at ASC")
    abstract fun observeEvents(orderId: Long): Flow<List<ProductionEventEntity>>

    @Query("SELECT * FROM orders WHERE reference = :reference")
    abstract suspend fun byReference(reference: String): OrderEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    protected abstract suspend fun insert(order: OrderEntity): Long

    @androidx.room.Update
    protected abstract suspend fun update(order: OrderEntity)

    @Query("DELETE FROM production_events WHERE order_id = :orderId")
    protected abstract suspend fun deleteEvents(orderId: Long)

    @Insert
    protected abstract suspend fun insertEvents(events: List<ProductionEventEntity>)

    /**
     * Stores the server's copy of an order and its history, replacing what was cached. Keeps
     * the local id and what the customer last saw. Returns the local id.
     */
    @androidx.room.Transaction
    open suspend fun replace(order: OrderEntity, events: List<ProductionEventEntity>): Long {
        val existing = byReference(order.reference)
        val id = if (existing == null) {
            insert(order.copy(id = 0))
        } else {
            update(order.copy(id = existing.id, lastSeenStage = existing.lastSeenStage, designId = order.designId ?: existing.designId))
            existing.id
        }
        deleteEvents(id)
        if (events.isNotEmpty()) insertEvents(events.map { it.copy(id = 0, orderId = id) })
        return id
    }

    @Query("UPDATE orders SET last_seen_stage = :stage WHERE id = :id")
    abstract suspend fun markSeen(id: Long, stage: String)

    @Query("DELETE FROM orders WHERE reference NOT IN (:keep) AND is_sample = 0")
    abstract suspend fun deleteMissing(keep: List<String>)

    @Query("DELETE FROM orders")
    abstract suspend fun clear()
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
