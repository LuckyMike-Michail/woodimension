package com.woodimension.app.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.woodimension.app.data.local.WoodimensionDatabase
import com.woodimension.app.data.preferences.StudioDraftStore
import com.woodimension.app.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Profile › Your data: export everything to one file, restore it, or delete it all. Works on
 * the database rows directly, so nothing is lost or reshaped on the way.
 */
class BackupManager(
    private val context: Context,
    private val database: WoodimensionDatabase,
    private val preferences: UserPreferencesRepository,
    private val drafts: StudioDraftStore,
    private val appVersion: String,
) {
    private val dao get() = database.backupDao()

    /** The database version this app writes (WoodimensionDatabase.version). */
    val databaseVersion: Int get() = database.openHelper.readableDatabase.version

    /** Design references with their designs' ids, for capturing preview images before export. */
    suspend fun snapshot(includeCodes: Boolean): BackupContents = withContext(Dispatchers.IO) {
        BackupContents(
            appVersion = appVersion,
            databaseVersion = databaseVersion,
            exportedAt = System.currentTimeMillis(),
            includesCodes = includeCodes,
            designs = dao.designs(),
            products = dao.products(),
            achievements = dao.achievements(),
            orders = dao.orders(),
            events = dao.events(),
            settings = preferences.exportSettings(),
        )
    }

    /** Writes the export to [uri] (chosen with the system file picker). */
    suspend fun export(uri: Uri, contents: BackupContents, previews: Map<String, ByteArray>) = withContext(Dispatchers.IO) {
        val json = BackupFormat.encode(contents)
        val readme = BackupZip.readme(contents.appVersion, contents.databaseVersion, contents.includesCodes)
        context.contentResolver.openOutputStream(uri, "wt")?.use { BackupZip.write(it, json, readme, previews) }
            ?: error("Couldn't open the file")
    }

    /** Reads and checks a file, without changing anything. */
    suspend fun read(uri: Uri): BackupRead = withContext(Dispatchers.IO) {
        val stream = runCatching { context.contentResolver.openInputStream(uri) }.getOrNull()
            ?: return@withContext BackupRead.Failed(BackupProblem.Broken)
        when (val zip = stream.use { BackupZip.readData(it) }) {
            is BackupZip.Result.Failed -> BackupRead.Failed(zip.problem)
            is BackupZip.Result.Ok -> BackupFormat.decode(zip.json, databaseVersion)
        }
    }

    /** Restores a checked file. Returns how many items were already here and skipped (Add only). */
    suspend fun restore(contents: BackupContents, mode: RestoreMode): Int = withContext(Dispatchers.IO) {
        var skipped = 0
        database.withTransaction {
            val plan = BackupMerge.plan(
                contents, mode,
                existingDesignRefs = dao.designs().map { it.reference }.toSet(),
                existingCodes = dao.products().map { it.registrationCode }.toSet(),
                existingSerials = dao.products().map { it.serialNumber }.filter { it.isNotBlank() }.toSet(),
                existingPieceKeys = dao.products().map(BackupMerge::pieceKey).toSet(),
                existingOrderRefs = dao.orders().map { it.reference }.toSet(),
                existingAchievements = dao.achievements(),
            )
            skipped = plan.skipped
            if (mode == RestoreMode.Replace) {
                dao.deleteEverything()
                plan.designs.forEach { dao.insertDesign(it) }
                plan.products.forEach { dao.insertProduct(it) }
                plan.achievements.forEach { dao.upsertAchievement(it) }
                plan.orders.forEach { dao.insertOrder(it) }
                plan.eventsByOldOrder.values.flatten().forEach { dao.insertEvent(it) }
            } else {
                val designIds = plan.designs.associate { it.id to dao.insertDesign(it.copy(id = 0)) }
                plan.products.forEach { dao.insertProduct(it.copy(id = 0)) }
                plan.achievements.forEach { dao.upsertAchievement(it) }
                plan.orders.forEach { order ->
                    val newId = dao.insertOrder(order.copy(id = 0, designId = order.designId?.let { designIds[it] }))
                    plan.eventsByOldOrder[order.id].orEmpty().forEach { dao.insertEvent(it.copy(id = 0, orderId = newId)) }
                }
            }
        }
        preferences.restoreSettings(contents.settings, replace = mode == RestoreMode.Replace)
        skipped
    }

    /** Wipes everything this app keeps on the phone. The welcome tour shows again afterwards. */
    suspend fun deleteAll() = withContext(Dispatchers.IO) {
        dao.deleteEverything()
        drafts.clear()
        // Gift codes this phone was waiting on (Phase 3).
        context.getSharedPreferences("gift_offers", android.content.Context.MODE_PRIVATE).edit().clear().commit()
        context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
        preferences.clearAll()
    }
}
