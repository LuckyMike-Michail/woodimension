package com.woodimension.studio.data

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.functions.FirebaseFunctionsException
import com.woodimension.shared.Collections
import com.woodimension.shared.CloudFunctions
import com.woodimension.shared.CommunityCheck
import com.woodimension.shared.NewsDraft
import com.woodimension.shared.NewsRules
import com.woodimension.shared.PollDraft
import com.woodimension.shared.PollRules
import com.woodimension.studio.cloud.StudioCloud
import com.woodimension.studio.cloud.await
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

internal fun describeCloudError(e: Exception): String = when {
    e is FirebaseFirestoreException && e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED -> "Not allowed: the server refused this change."
    e is FirebaseFirestoreException && e.code == FirebaseFirestoreException.Code.UNAVAILABLE -> "Couldn't reach the backend. Check the connection."
    e is FirebaseFunctionsException -> when (e.code) {
        FirebaseFunctionsException.Code.PERMISSION_DENIED -> "Only staff can do this."
        FirebaseFunctionsException.Code.UNAVAILABLE, FirebaseFunctionsException.Code.NOT_FOUND ->
            "Couldn't reach Woodimension's server functions. If this is the live project, they may not be deployed yet."
        else -> e.message?.take(160) ?: "Something went wrong."
    }
    else -> e.message?.take(160) ?: "Something went wrong."
}

private fun Timestamp?.millis(): Long? = this?.let { it.seconds * 1000 + it.nanoseconds / 1_000_000 }

// ─────────────────────────────── news ───────────────────────────────

data class StudioNews(
    val id: String, val title: String, val tag: String, val summary: String, val body: String, val featured: Boolean,
    val published: Boolean, val publishAtMillis: Long?, val sendPush: Boolean, val pushed: Boolean,
) {
    /** Published, but its time hasn't come yet: customers can't see it. */
    fun isScheduled(nowMillis: Long) = published && (publishAtMillis ?: 0) > nowMillis
}

class NewsRepository(private val cloud: StudioCloud) {
    private val col get() = cloud.firestore.collection(Collections.ANNOUNCEMENTS)

    fun newId(): String = col.document().id

    fun posts(): Flow<Loadable<List<StudioNews>>> = callbackFlow {
        val reg = col.orderBy("createdAt", Query.Direction.DESCENDING).addSnapshotListener { snap, error ->
            if (error != null) trySend(Loadable.Failed(describeCloudError(error)))
            else if (snap != null) trySend(Loadable.Loaded(snap.documents.map { d ->
                StudioNews(
                    id = d.id, title = d.getString("title") ?: "", tag = d.getString("tag") ?: "", summary = d.getString("summary") ?: "",
                    body = d.getString("body") ?: "", featured = d.getBoolean("featured") == true,
                    published = d.getString("status") == "published", publishAtMillis = d.getTimestamp("publishAt").millis(),
                    sendPush = d.getBoolean("sendPush") == true, pushed = d.getBoolean("pushed") == true,
                )
            }))
        }
        awaitClose { reg.remove() }
    }

    /**
     * Saves a post. [publishAtMillis] null keeps it a draft; a time in the past or now publishes it straight away,
     * a time in the future schedules it. A push goes out once, when the post goes live (if asked for).
     */
    suspend fun save(id: String, isNew: Boolean, draft: NewsDraft, publishAtMillis: Long?, nowMillis: Long): SaveResult {
        (NewsRules.check(draft) as? CommunityCheck.Invalid)?.let { return SaveResult.Problem(it.message) }
        val fields = mutableMapOf<String, Any?>(
            "title" to draft.title.trim(), "tag" to draft.tag.trim(), "summary" to draft.summary.trim(), "body" to draft.body.trim(),
            "featured" to draft.featured, "sendPush" to draft.sendPush, "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (publishAtMillis == null) {
            fields["status"] = "draft"
            fields["publishAt"] = Timestamp.now()
        } else {
            fields["status"] = "published"
            fields["publishAt"] = Timestamp(java.util.Date(minOf(publishAtMillis, Long.MAX_VALUE)))
        }
        return try {
            if (isNew) col.document(id).set(fields + mapOf("pushed" to false, "createdAt" to FieldValue.serverTimestamp())).await()
            else col.document(id).update(fields).await()
            SaveResult.Saved(id)
        } catch (e: Exception) { SaveResult.Problem(describeCloudError(e)) }
    }

    suspend fun unpublish(id: String): SaveResult = try {
        col.document(id).update(mapOf("status" to "draft", "updatedAt" to FieldValue.serverTimestamp())).await(); SaveResult.Saved(id)
    } catch (e: Exception) { SaveResult.Problem(describeCloudError(e)) }

    suspend fun delete(id: String): SaveResult = try { col.document(id).delete().await(); SaveResult.Saved(id) } catch (e: Exception) { SaveResult.Problem(describeCloudError(e)) }
}

// ─────────────────────────────── polls ───────────────────────────────

data class StudioPoll(
    val id: String, val title: String, val description: String, val topic: String, val options: List<Pair<String, String>>,
    val closesAtMillis: Long, val resultsPublished: Boolean, val counts: Map<String, Long>, val total: Long,
) {
    fun isOpen(nowMillis: Long) = nowMillis < closesAtMillis
}

class PollsRepository(private val cloud: StudioCloud) {
    private val col get() = cloud.firestore.collection(Collections.POLLS)
    fun newId(): String = col.document().id

    /** Polls with their private tallies (staff only). */
    fun polls(): Flow<Loadable<List<StudioPoll>>> = callbackFlow {
        var polls: List<com.google.firebase.firestore.DocumentSnapshot>? = null
        var tallies: Map<String, Pair<Map<String, Long>, Long>> = emptyMap()
        fun emit() {
            val p = polls ?: return
            trySend(Loadable.Loaded(p.map { d ->
                @Suppress("UNCHECKED_CAST")
                val opts = (d.get("options") as? List<Map<String, Any?>>).orEmpty().map { (it["id"] as? String ?: "") to (it["label"] as? String ?: "") }
                val t = tallies[d.id]
                StudioPoll(
                    d.id, d.getString("title") ?: "", d.getString("description") ?: "", d.getString("topic") ?: "", opts,
                    d.getTimestamp("closesAt").millis() ?: 0, d.getBoolean("resultsPublished") == true, t?.first ?: emptyMap(), t?.second ?: 0,
                )
            }))
        }
        val r1 = col.orderBy("closesAt", Query.Direction.DESCENDING).addSnapshotListener { snap, error ->
            if (error != null) trySend(Loadable.Failed(describeCloudError(error))) else { polls = snap?.documents; emit() }
        }
        val r2 = cloud.firestore.collection(Collections.POLL_TALLIES).addSnapshotListener { snap, _ ->
            if (snap != null) {
                tallies = snap.documents.associate { d ->
                    @Suppress("UNCHECKED_CAST")
                    val counts = (d.get("counts") as? Map<String, Any?>).orEmpty().mapValues { (it.value as? Number)?.toLong() ?: 0L }
                    d.id to (counts to ((d.get("total") as? Number)?.toLong() ?: 0L))
                }
                emit()
            }
        }
        awaitClose { r1.remove(); r2.remove() }
    }

    suspend fun create(id: String, draft: PollDraft, nowMillis: Long): SaveResult {
        (PollRules.check(draft, nowMillis) as? CommunityCheck.Invalid)?.let { return SaveResult.Problem(it.message) }
        val labels = draft.options.map { it.trim() }
        val ids = PollRules.optionIds(labels)
        return try {
            col.document(id).set(mapOf(
                "title" to draft.title.trim(), "description" to draft.description.trim(), "topic" to draft.topic,
                "options" to ids.zip(labels).map { (i, l) -> mapOf("id" to i, "label" to l) },
                "closesAt" to Timestamp(java.util.Date(draft.closesAtEpochMillis!!)), "resultsPublished" to false,
                "sendPush" to draft.sendPush, "createdAt" to FieldValue.serverTimestamp(),
            )).await()
            SaveResult.Saved(id)
        } catch (e: Exception) { SaveResult.Problem(describeCloudError(e)) }
    }

    suspend fun publishResults(id: String): SaveResult = try {
        cloud.functions.getHttpsCallable(CloudFunctions.ADMIN_PUBLISH_POLL_RESULTS).call(mapOf("pollId" to id)).await(); SaveResult.Saved(id)
    } catch (e: Exception) { SaveResult.Problem(describeCloudError(e)) }
}

// ─────────────────────────────── codes ───────────────────────────────

/** A freshly made certificate code (private, shown once) and the piece's public serial number. */
data class NewCode(val code: String, val serial: String?) {
    /** One line for printing or sharing: "WD-KC-ABCD   serial WDS-2026-KC-00001". */
    val line: String get() = if (serial == null) code else "$code   serial $serial"
}

class CodesRepository(private val cloud: StudioCloud) {
    /**
     * Makes a batch of codes. The plain codes come back once (the server keeps only their hashes), each with the
     * piece's public serial number to print beside it.
     */
    suspend fun create(categoryId: String, count: Int, productName: String, batch: String, woodId: String): Result<List<NewCode>> = try {
        val res = cloud.functions.getHttpsCallable(CloudFunctions.ADMIN_CREATE_CODES).call(
            mapOf("categoryId" to categoryId, "count" to count, "productName" to productName.trim().ifEmpty { null }, "batch" to batch.trim().ifEmpty { null }, "woodId" to woodId),
        ).await()
        @Suppress("UNCHECKED_CAST")
        val data = res.data as? Map<String, Any?>
        val codes = (data?.get("codes") as? List<Any?>).orEmpty().filterIsInstance<String>()
        val serials = (data?.get("serials") as? List<Any?>).orEmpty().map { it as? String }
        Result.success(codes.mapIndexed { i, code -> NewCode(code, serials.getOrNull(i)) })
    } catch (e: Exception) { Result.failure(IllegalStateException(describeCloudError(e))) }

    /** How many codes exist and how many have been claimed (staff can read the code records, not the codes). */
    suspend fun stats(): Pair<Int, Int>? = try {
        val snap = cloud.firestore.collection(Collections.REDEMPTION_CODES).get().await()
        snap.size() to snap.documents.count { it.getString("redeemedBy") != null }
    } catch (e: Exception) { null }
}
