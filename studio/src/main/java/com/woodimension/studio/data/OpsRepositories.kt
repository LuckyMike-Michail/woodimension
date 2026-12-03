package com.woodimension.studio.data

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.Query
import com.woodimension.shared.CloudFunctions
import com.woodimension.shared.Collections
import com.woodimension.shared.FlagIds
import com.woodimension.shared.SupportKind
import com.woodimension.studio.cloud.StudioCloud
import com.woodimension.studio.cloud.await
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import org.json.JSONArray

private fun Any?.millis(): Long? = (this as? Timestamp)?.let { it.seconds * 1000 + it.nanoseconds / 1_000_000 }

// ─────────────────────────────── support ───────────────────────────────

data class StudioTicket(val id: String, val kind: SupportKind, val subject: String, val open: Boolean, val updatedAtMillis: Long?)
data class StudioMessage(val id: String, val fromStaff: Boolean, val text: String, val atMillis: Long?)

/** The support inbox. Staff read what customers chose to write, reply, and close or reopen a conversation. */
class SupportInbox(private val cloud: StudioCloud) {
    private val tickets get() = cloud.firestore.collection(Collections.SUPPORT_TICKETS)

    /** The [limit] most recently active conversations plus EVERY open one, so paging never hides a customer waiting for a reply. */
    fun tickets(limit: Long = PAGE_SIZE): Flow<Loadable<List<StudioTicket>>> = callbackFlow {
        var recent: List<StudioTicket>? = null
        var open: List<StudioTicket>? = null
        fun toTicket(d: com.google.firebase.firestore.DocumentSnapshot) =
            StudioTicket(d.id, SupportKind.fromId(d.getString("kind")), d.getString("subject").orEmpty(), d.getString("status") != "closed", d.get("updatedAt").millis())
        fun emit() {
            val r = recent ?: return
            val o = open ?: return
            trySend(Loadable.Loaded((r + o).distinctBy { it.id }.sortedByDescending { it.updatedAtMillis ?: Long.MIN_VALUE }))
        }
        val recentReg = tickets.orderBy("updatedAt", Query.Direction.DESCENDING).limit(limit).addSnapshotListener { snap, error ->
            if (error != null) trySend(Loadable.Failed(describeCloudError(error)))
            else if (snap != null) { recent = snap.documents.map(::toTicket); emit() }
        }
        val openReg = tickets.whereEqualTo("status", "open").addSnapshotListener { snap, error ->
            if (error != null) trySend(Loadable.Failed(describeCloudError(error)))
            else if (snap != null) { open = snap.documents.map(::toTicket); emit() }
        }
        awaitClose { recentReg.remove(); openReg.remove() }
    }

    companion object { const val PAGE_SIZE = 50L }

    fun messages(ticketId: String): Flow<Loadable<List<StudioMessage>>> = callbackFlow {
        val reg = tickets.document(ticketId).collection("messages").orderBy("at").addSnapshotListener { snap, error ->
            if (error != null) trySend(Loadable.Failed(describeCloudError(error)))
            else if (snap != null) trySend(Loadable.Loaded(snap.documents.map { d -> StudioMessage(d.id, d.getString("author") == "staff", d.getString("text").orEmpty(), d.get("at").millis()) }))
        }
        awaitClose { reg.remove() }
    }

    suspend fun reply(ticketId: String, text: String): SaveResult {
        val clean = text.trim()
        if (clean.isEmpty() || clean.length > 2000) return SaveResult.Problem("Write a reply of up to 2000 characters.")
        return try {
            val ref = tickets.document(ticketId)
            val batch = cloud.firestore.batch()
            batch.set(ref.collection("messages").document(), mapOf("author" to "staff", "text" to clean, "at" to FieldValue.serverTimestamp()))
            batch.update(ref, mapOf("updatedAt" to FieldValue.serverTimestamp(), "lastStaffReplyAt" to FieldValue.serverTimestamp()))
            batch.commit().await()
            SaveResult.Saved(ticketId)
        } catch (e: Exception) { SaveResult.Problem(describeCloudError(e)) }
    }

    suspend fun setOpen(ticketId: String, open: Boolean): SaveResult = try {
        tickets.document(ticketId).update(
            mapOf("status" to if (open) "open" else "closed", "closedAt" to (if (open) FieldValue.delete() else FieldValue.serverTimestamp()), "updatedAt" to FieldValue.serverTimestamp()),
        ).await()
        SaveResult.Saved(ticketId)
    } catch (e: Exception) { SaveResult.Problem(describeCloudError(e)) }
}

// ─────────────────────────────── remote config ───────────────────────────────

data class StudioFlag(val id: String, val enabled: Boolean, val text: String, val value: Int?)

/** The switches customers' apps read: maintenance mode, a notice, and a minimum version. */
class FlagsRepository(private val cloud: StudioCloud) {
    private val col get() = cloud.firestore.collection(Collections.FEATURE_FLAGS)

    fun flags(): Flow<Loadable<Map<String, StudioFlag>>> = callbackFlow {
        val reg = col.addSnapshotListener { snap, error ->
            if (error != null) trySend(Loadable.Failed(describeCloudError(error)))
            else if (snap != null) trySend(Loadable.Loaded(snap.documents.associate { d: DocumentSnapshot ->
                d.id to StudioFlag(d.id, d.getBoolean("enabled") == true, d.getString("text").orEmpty(), (d.get("value") as? Number)?.toInt())
            }))
        }
        awaitClose { reg.remove() }
    }

    suspend fun save(id: String, enabled: Boolean, text: String?, value: Int?): SaveResult {
        if (id !in listOf(FlagIds.MAINTENANCE, FlagIds.NOTICE, FlagIds.MIN_VERSION)) return SaveResult.Problem("Unknown switch.")
        if (text != null && text.length > 300) return SaveResult.Problem("The text can be at most 300 characters.")
        if (value != null && value < 0) return SaveResult.Problem("The version number can't be negative.")
        return try {
            val data = buildMap<String, Any> {
                put("enabled", enabled); put("updatedAt", FieldValue.serverTimestamp())
                if (!text.isNullOrBlank()) put("text", text.trim())
                if (value != null) put("value", value)
            }
            col.document(id).set(data).await()
            SaveResult.Saved(id)
        } catch (e: Exception) { SaveResult.Problem(describeCloudError(e)) }
    }
}

// ─────────────────────────────── labs ───────────────────────────────

val LabsStatuses = listOf("Planned", "Exploring", "Prototype", "Testing")
data class StudioLabsProject(val id: String, val title: String, val summary: String, val details: String, val status: String, val sortOrder: Int, val published: Boolean)

/** Woodimension Labs projects, shown in the customer app's Labs. */
class LabsRepository(private val cloud: StudioCloud) {
    private val col get() = cloud.firestore.collection(Collections.LABS_PROJECTS)
    fun newId(): String = col.document().id

    fun projects(): Flow<Loadable<List<StudioLabsProject>>> = callbackFlow {
        val reg = col.addSnapshotListener { snap, error ->
            if (error != null) trySend(Loadable.Failed(describeCloudError(error)))
            else if (snap != null) trySend(Loadable.Loaded(snap.documents.map { d ->
                StudioLabsProject(d.id, d.getString("title").orEmpty(), d.getString("summary").orEmpty(), d.getString("details").orEmpty(),
                    d.getString("status") ?: "Planned", (d.get("sortOrder") as? Number)?.toInt() ?: 0, d.getBoolean("published") == true)
            }.sortedWith(compareBy({ it.sortOrder }, { it.title }))))
        }
        awaitClose { reg.remove() }
    }

    suspend fun save(id: String, p: StudioLabsProject): SaveResult {
        when {
            p.title.trim().length < 2 -> return SaveResult.Problem("Give the project a title of at least 2 characters.")
            p.title.trim().length > 80 -> return SaveResult.Problem("The title can be at most 80 characters.")
            p.summary.trim().length > 200 -> return SaveResult.Problem("The summary can be at most 200 characters.")
            p.details.trim().length > 1500 -> return SaveResult.Problem("The details can be at most 1500 characters.")
            p.status !in LabsStatuses -> return SaveResult.Problem("Choose a stage.")
        }
        return try {
            col.document(id).set(mapOf(
                "title" to p.title.trim(), "summary" to p.summary.trim(), "details" to p.details.trim(), "status" to p.status,
                "sortOrder" to p.sortOrder, "published" to p.published, "updatedAt" to FieldValue.serverTimestamp(),
            )).await()
            SaveResult.Saved(id)
        } catch (e: Exception) { SaveResult.Problem(describeCloudError(e)) }
    }

    suspend fun delete(id: String): SaveResult = try { col.document(id).delete().await(); SaveResult.Saved(id) } catch (e: Exception) { SaveResult.Problem(describeCloudError(e)) }
}

// ─────────────────────────────── releases ───────────────────────────────

data class GithubRelease(val tag: String, val title: String, val date: String, val files: List<String>, val isStudio: Boolean)

/** Lists the published versions of both apps from GitHub, and publishes the "a new version is out" notice customers see. */
class ReleasesRepository(private val cloud: StudioCloud, private val fetch: suspend () -> String = { httpGet(StudioUpdateConfig.LIST_API) }) {
    suspend fun list(): Result<List<GithubRelease>> = try { Result.success(parse(fetch())) } catch (e: Exception) { Result.failure(IllegalStateException("Couldn't reach GitHub. Check the connection and try again.")) }

    /** Staff announce a version: the customer app shows a card on Home (and treats [minVersionCode] as the lowest allowed version, 0 for none). */
    suspend fun announce(versionName: String, versionCode: Int, notes: String, minVersionCode: Int): SaveResult {
        when {
            versionName.trim().isEmpty() || versionName.trim().length > 20 -> return SaveResult.Problem("Enter the version, like 0.4.0.")
            versionCode <= 0 -> return SaveResult.Problem("Enter the version code, a whole number like 17.")
            notes.trim().length > 1000 -> return SaveResult.Problem("The notes can be at most 1000 characters.")
            minVersionCode < 0 || minVersionCode > versionCode -> return SaveResult.Problem("The minimum version code can't be above the new version.")
        }
        return try {
            cloud.firestore.collection(Collections.APP_RELEASES).document("customer").set(mapOf(
                "versionName" to versionName.trim(), "versionCode" to versionCode, "notes" to notes.trim(),
                "minVersionCode" to minVersionCode, "publishedAt" to FieldValue.serverTimestamp(),
            )).await()
            SaveResult.Saved("customer")
        } catch (e: Exception) { SaveResult.Problem(describeCloudError(e)) }
    }

    /** Takes the notice down. */
    suspend fun withdraw(): SaveResult = try { cloud.firestore.collection(Collections.APP_RELEASES).document("customer").delete().await(); SaveResult.Saved("customer") } catch (e: Exception) { SaveResult.Problem(describeCloudError(e)) }

    companion object {
        fun parse(json: String): List<GithubRelease> {
            val array = JSONArray(json)
            return (0 until array.length()).map { array.getJSONObject(it) }.filter { !it.optBoolean("draft", false) }.map { o ->
                val assets = o.optJSONArray("assets")
                GithubRelease(
                    tag = o.optString("tag_name"), title = o.optString("name").ifBlank { o.optString("tag_name") }, date = o.optString("published_at").take(10),
                    files = (0 until (assets?.length() ?: 0)).map { assets!!.getJSONObject(it).optString("name") },
                    isStudio = o.optString("tag_name").startsWith(StudioUpdateConfig.TAG_PREFIX),
                )
            }
        }
    }
}

// ─────────────────────────────── cloud monitor ───────────────────────────────

data class StudioStats(val counts: Map<String, Long>, val atMillis: Long?)

/** Business totals (orders, open conversations...) written daily by a function. Never anything about a customer. */
class StatsRepository(private val cloud: StudioCloud) {
    fun stats(): Flow<Loadable<StudioStats?>> = callbackFlow {
        val reg = cloud.firestore.collection(Collections.ADMIN_STATS).document("latest").addSnapshotListener { d, error ->
            if (error != null) trySend(Loadable.Failed(describeCloudError(error)))
            else if (d != null) {
                @Suppress("UNCHECKED_CAST")
                val counts = (d.get("counts") as? Map<String, Any?>)?.mapValues { (it.value as? Number)?.toLong() ?: 0L }
                trySend(Loadable.Loaded(if (counts == null) null else StudioStats(counts, d.get("at").millis())))
            }
        }
        awaitClose { reg.remove() }
    }

    suspend fun refresh(): SaveResult = try {
        cloud.functions.getHttpsCallable(CloudFunctions.ADMIN_REFRESH_STATS).call().await(); SaveResult.Saved("stats")
    } catch (e: Exception) { SaveResult.Problem(describeCloudError(e)) }
}
