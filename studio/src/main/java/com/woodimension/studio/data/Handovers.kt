package com.woodimension.studio.data

import com.google.firebase.Timestamp
import com.google.firebase.firestore.Query
import com.google.firebase.functions.FirebaseFunctionsException
import com.woodimension.shared.CloudFunctions
import com.woodimension.shared.Collections
import com.woodimension.shared.OrderStatus
import com.woodimension.shared.PickupCode
import com.woodimension.studio.cloud.StudioCloud
import com.woodimension.studio.cloud.await
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.time.Instant

/** The three Handovers lists. */
data class HandoverLists(val waiting: List<StudioOrder>, val posted: List<StudioOrder>, val handedOver: List<StudioOrder>)

/** What scanning (or typing) a pickup code found. */
sealed interface HandoverLookup {
    data class Found(val order: StudioOrder, val code: PickupCode.Scanned) : HandoverLookup
    data class Problem(val message: String) : HandoverLookup
}

/** Orders waiting to be collected, posted ones, recent handovers, and the handover itself (a checked server call). */
class HandoversRepository(private val cloud: StudioCloud) {

    fun lists(): Flow<Loadable<HandoverLists>> = callbackFlow {
        var waiting: List<StudioOrder>? = null
        var posted: List<StudioOrder>? = null
        var done: List<StudioOrder>? = null
        fun emit() {
            val w = waiting ?: return
            val p = posted ?: return
            val d = done ?: return
            trySend(Loadable.Loaded(HandoverLists(w.sortedBy { it.updatedAt ?: Instant.EPOCH }, p.sortedByDescending { it.updatedAt ?: Instant.EPOCH }, d)))
        }
        val col = cloud.firestore.collection(Collections.ORDERS)
        fun fail(e: Exception) { trySend(Loadable.Failed(describeCloudError(e))) }
        val a = col.whereEqualTo("status", OrderStatus.ReadyForCollection.id).addSnapshotListener { s, e ->
            if (e != null) fail(e) else if (s != null) { waiting = s.documents.mapNotNull { it.toOrder() }; emit() }
        }
        val b = col.whereEqualTo("status", OrderStatus.Shipped.id).addSnapshotListener { s, e ->
            if (e != null) fail(e) else if (s != null) { posted = s.documents.mapNotNull { it.toOrder() }; emit() }
        }
        val c = col.whereEqualTo("status", OrderStatus.Collected.id).orderBy("updatedAt", Query.Direction.DESCENDING).limit(RECENT)
            .addSnapshotListener { s, e ->
                if (e != null) fail(e) else if (s != null) { done = s.documents.mapNotNull { it.toOrder() }; emit() }
            }
        awaitClose { a.remove(); b.remove(); c.remove() }
    }

    /** Reads the order a scanned or typed code points to. */
    suspend fun lookUp(text: String): HandoverLookup {
        val code = PickupCode.parse(text) ?: return HandoverLookup.Problem("That isn't a Woodimension pickup code. It should start with WDO-.")
        return try {
            val snap = cloud.firestore.collection(Collections.ORDERS).document(code.reference).get().await()
            val order = snap.toOrder() ?: return HandoverLookup.Problem("No order has the reference ${code.reference}.")
            HandoverLookup.Found(order, code)
        } catch (e: Exception) {
            HandoverLookup.Problem(describeCloudError(e))
        }
    }

    /** Hands the piece over. The server checks the secret (if there is one), the status and that it happens once. */
    suspend fun handOver(code: PickupCode.Scanned): ActionResult = try {
        val payload = buildMap<String, Any> {
            put("orderId", code.reference)
            val secret = code.secret
            if (secret != null) put("secret", secret) else put("withoutCode", true)
        }
        cloud.functions.getHttpsCallable(CloudFunctions.ADMIN_CONFIRM_HANDOVER).call(payload).await()
        ActionResult.Done
    } catch (e: Exception) {
        val functions = e as? FirebaseFunctionsException ?: e.cause as? FirebaseFunctionsException
        val serverWords = functions?.message?.takeIf { functions.code != FirebaseFunctionsException.Code.UNAVAILABLE && it.length > 12 && it != it.uppercase() }
        // The server's own words explain a wrong code, a wrong status or a second handover; anything else is described plainly.
        ActionResult.Problem(serverWords ?: describeCloudError(e))
    }

    private fun com.google.firebase.firestore.DocumentSnapshot.toOrder(): StudioOrder? {
        val data = data ?: return null
        return StudioOrder.fromMap(id, data) { (it as? Timestamp)?.let { t -> Instant.ofEpochSecond(t.seconds, t.nanoseconds.toLong()) } }
    }

    companion object {
        const val RECENT = 30L

        /** Why a scanned order can't be handed over, or null if it can. */
        fun blocker(order: StudioOrder): String? = when (order.status) {
            OrderStatus.ReadyForCollection -> null
            OrderStatus.Collected -> "Already handed over" + (order.collectedAt?.let { " on ${HandoverFormat.time(it)}" } ?: "") + ". Don't hand anything over again."
            OrderStatus.Shipped, OrderStatus.Completed -> "This order was posted, not collected in person."
            OrderStatus.Cancelled -> "This order was cancelled. Don't hand anything over."
            OrderStatus.Declined -> "This request was declined. There's nothing to hand over."
            null -> "Studio doesn't know this order's status (${order.statusId})."
            else -> "Not ready yet: it's at \"${order.status.label}\"."
        }
    }
}

object HandoverFormat {
    private val formatter = java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm").withZone(java.time.ZoneId.systemDefault())
    fun time(at: Instant): String = formatter.format(at)
}
