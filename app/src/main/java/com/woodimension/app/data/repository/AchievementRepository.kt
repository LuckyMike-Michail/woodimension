package com.woodimension.app.data.repository

import com.woodimension.app.data.local.AchievementDao
import com.woodimension.app.data.local.AchievementProgressEntity
import com.woodimension.app.data.model.AchievementDefinition
import com.woodimension.app.data.model.AchievementId
import com.woodimension.app.data.model.AchievementState
import com.woodimension.app.data.model.Achievements
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant

class AchievementRepository(private val dao: AchievementDao) {

    private val mutex = Mutex()
    private val unlocks = MutableSharedFlow<AchievementDefinition>(extraBufferCapacity = 8)

    /** Emits once each time an achievement becomes unlocked (drives the unlock animation). */
    val unlockEvents: SharedFlow<AchievementDefinition> = unlocks.asSharedFlow()

    val achievements: Flow<List<AchievementState>> = dao.observeAll().map { rows ->
        val byId = rows.associateBy { it.id }
        Achievements.all.map { definition ->
            val row = byId[definition.id.key]
            AchievementState(
                definition = definition,
                progress = row?.progress ?: 0,
                unlockedAt = row?.unlockedAt?.let(Instant::ofEpochMilli),
            )
        }
    }

    suspend fun unlock(id: AchievementId) {
        setProgress(id, Achievements.byId(id).target)
    }

    /** Sets progress (never changes an unlocked badge) and unlocks when the target is reached. */
    suspend fun setProgress(id: AchievementId, progress: Int) {
        val definition = Achievements.byId(id)
        var newlyUnlocked = false
        mutex.withLock {
            val existing = dao.get(id.key)
            if (existing?.unlockedAt == null) {
                val clamped = progress.coerceIn(0, definition.target)
                val unlockedAt = if (clamped >= definition.target) System.currentTimeMillis() else null
                dao.upsert(AchievementProgressEntity(id.key, clamped, unlockedAt))
                newlyUnlocked = unlockedAt != null
            }
        }
        if (newlyUnlocked) unlocks.tryEmit(definition)
    }

    suspend fun reset() {
        dao.clear()
    }
}
