package com.woodimension.studio.data

import com.google.firebase.Timestamp
import com.google.firebase.firestore.Query
import com.woodimension.shared.CloudFunctions
import com.woodimension.shared.Collections
import com.woodimension.studio.cloud.StudioCloud
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

// ─────────────────────────────── Trends ───────────────────────────────

/** One week or month: requests that came in, orders finished (collected or completed). */
data class TrendPeriod(val start: String, val requests: Int, val finished: Int)
data class TrendProduct(val name: String, val count: Int)

/**
 * Trends worked out by the server once a day (adminStats/trends) from Woodimension's own orders: dates, statuses and
 * product ids only. Nothing here comes from tracking customers, and nobody is named.
 */
data class StudioTrends(
    val weeks: List<TrendPeriod>,
    val months: List<TrendPeriod>,
    val finishedCount: Int,
    val averageDays: Double?,
    val medianDays: Double?,
    val finished: Int,
    val declined: Int,
    val cancelled: Int,
    val open: Int,
    val topProducts: List<TrendProduct>,
    val atMillis: Long?,
) {
    companion object {
        /** Reads the stored document defensively: a missing or odd field becomes empty or 0, never a crash. */
        fun fromMap(d: Map<String, Any?>, atMillis: Long?): StudioTrends {
            fun int(v: Any?) = (v as? Number)?.toInt() ?: 0
            fun dbl(v: Any?) = (v as? Number)?.toDouble()
            fun map(v: Any?): Map<*, *> = v as? Map<*, *> ?: emptyMap<String, Any?>()
            fun periods(v: Any?) = (v as? List<*>).orEmpty().mapNotNull { p ->
                val m = p as? Map<*, *> ?: return@mapNotNull null
                TrendPeriod(m["start"] as? String ?: return@mapNotNull null, int(m["requests"]), int(m["finished"]))
            }
            val days = map(d["daysToFinish"])
            val outcomes = map(d["outcomes"])
            return StudioTrends(
                weeks = periods(d["weeks"]),
                months = periods(d["months"]),
                finishedCount = int(days["count"]),
                averageDays = dbl(days["average"]),
                medianDays = dbl(days["median"]),
                finished = int(outcomes["finished"]), declined = int(outcomes["declined"]),
                cancelled = int(outcomes["cancelled"]), open = int(outcomes["open"]),
                topProducts = (d["topProducts"] as? List<*>).orEmpty().mapNotNull { p ->
                    val m = p as? Map<*, *> ?: return@mapNotNull null
                    TrendProduct(m["name"] as? String ?: "Unknown", int(m["count"]))
                },
                atMillis = atMillis,
            )
        }
    }
}

class TrendsRepository(private val cloud: StudioCloud) {
    fun trends(): Flow<Loadable<StudioTrends?>> = callbackFlow {
        val reg = cloud.firestore.collection(Collections.ADMIN_STATS).document("trends").addSnapshotListener { d, error ->
            if (error != null) trySend(Loadable.Failed(describeCloudError(error)))
            else if (d != null) trySend(Loadable.Loaded(d.data?.let { StudioTrends.fromMap(it, (d.get("at") as? Timestamp)?.toDate()?.time) }))
        }
        awaitClose { reg.remove() }
    }

    /** Works the totals and trends out again now (the same call as Cloud monitor's Update now). */
    suspend fun refresh(): SaveResult = try {
        cloud.functions.getHttpsCallable(CloudFunctions.ADMIN_REFRESH_STATS).call().await(); SaveResult.Saved("trends")
    } catch (e: Exception) { SaveResult.Problem(describeCloudError(e)) }
}

// ─────────────────────────────── Security ───────────────────────────────

data class StaffMember(val uid: String, val email: String?, val name: String?, val lastSignIn: String?)
data class StaffList(val staff: List<StaffMember>, val appCheckEnforced: Boolean)
data class AuditEntry(val action: String, val orderId: String?, val from: String?, val to: String?, val by: String, val atMillis: Long?)

class SecurityRepository(private val cloud: StudioCloud) {
    suspend fun staff(): Loadable<StaffList> = try {
        val data = cloud.functions.getHttpsCallable(CloudFunctions.ADMIN_LIST_STAFF).call().await().data as? Map<*, *> ?: emptyMap<String, Any?>()
        val staff = (data["staff"] as? List<*>).orEmpty().mapNotNull { s ->
            val m = s as? Map<*, *> ?: return@mapNotNull null
            StaffMember(m["uid"] as? String ?: return@mapNotNull null, m["email"] as? String, m["name"] as? String, m["lastSignIn"] as? String)
        }
        Loadable.Loaded(StaffList(staff, data["appCheckEnforced"] == true))
    } catch (e: Exception) { Loadable.Failed(describeCloudError(e)) }

    /** The latest staff actions (status changes), newest first. Written by Studio and the server with each change. */
    fun recentActions(limit: Long = 20): Flow<Loadable<List<AuditEntry>>> = callbackFlow {
        val reg = cloud.firestore.collection(Collections.ADMIN_AUDIT_LOGS).orderBy("at", Query.Direction.DESCENDING).limit(limit)
            .addSnapshotListener { snap, error ->
                if (error != null) trySend(Loadable.Failed(describeCloudError(error)))
                else if (snap != null) trySend(Loadable.Loaded(snap.documents.map { d ->
                    AuditEntry(
                        action = d.getString("action") ?: "", orderId = d.getString("orderId"), from = d.getString("from"),
                        to = d.getString("to"), by = d.getString("by") ?: "", atMillis = d.getTimestamp("at")?.toDate()?.time,
                    )
                }))
            }
        awaitClose { reg.remove() }
    }
}
