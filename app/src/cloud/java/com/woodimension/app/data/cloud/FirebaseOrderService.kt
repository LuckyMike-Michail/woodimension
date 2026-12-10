package com.woodimension.app.data.cloud

import com.google.android.gms.tasks.Task
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.FieldValue
import com.woodimension.app.data.model.ManufacturingRequest
import com.woodimension.app.data.model.Order
import com.woodimension.app.data.remote.OrderService
import com.woodimension.app.data.remote.RemoteResult
import com.woodimension.app.data.remote.ServiceAvailability
import com.woodimension.app.data.remote.WireFormat
import com.woodimension.shared.Collections
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeout
import java.time.Instant
import java.security.SecureRandom
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Sends manufacturing requests to the backend and reads this guest's own orders back (debug: the local
 * emulators; release: the real project when configured). The request is written in one transaction that
 * the Firestore security rules check (own request only, first status, no price, one a minute). Nothing is
 * shown as received until the server has answered: offline, the transaction fails and the app says so (it
 * never queues a request and pretends it was sent).
 */
class FirebaseOrderService(private val identity: FirebaseGuestIdentity) : OrderService {
    override val availability: ServiceAvailability = ServiceAvailability.Available

    override suspend fun submit(request: ManufacturingRequest): RemoteResult<Order> = guarded {
        val design = request.design
        // Text, or the customer's own photo (which isn't sent: only that there is one).
        if (design.text.isBlank() && !design.hasPhoto && !design.hasBackPhoto) return@guarded RemoteResult.Rejected("Add your personalised text or a photo before sending the design.")
        if (!design.isSaved) return@guarded RemoteResult.Rejected("Save the design before sending it.")
        val uid = (identity.ensureGuest() as? GuestState.Guest)?.uid ?: return@guarded RemoteResult.Forbidden

        val reference = newReference()
        val db = identity.firestore
        val userRef = db.collection(Collections.USERS).document(uid)
        val orderRef = db.collection(Collections.ORDERS).document(reference)
        val designMap = CloudOrderMapper.jsonToMap(WireFormat.designToJson(design))
        val productId = request.productId ?: design.category.id
        // A basket: every piece goes in the order's items (the first is also its design, for older apps and Studio).
        val pieces = request.pieces
        if (pieces.size > com.woodimension.app.data.model.RequestPieces.MAX_PIECES) return@guarded RemoteResult.Rejected("A request can have up to ${com.woodimension.app.data.model.RequestPieces.MAX_PIECES} different designs.")
        if (pieces.any { p -> p.design.text.isBlank() && !p.design.hasPhoto && !p.design.hasBackPhoto }) return@guarded RemoteResult.Rejected("Every design needs personalised text or a photo.")
        val productName = com.woodimension.app.data.model.RequestPieces.orderName(pieces)
        if (request.isBasket) {
            // A basket goes through the server (submitOrder), which checks every piece; the database rules alone
            // can't check ten designs in one write.
            val items = pieces.map { p ->
                mapOf("productId" to p.productId, "productName" to p.productName.take(120), "design" to CloudOrderMapper.jsonToMap(WireFormat.designToJson(p.design)), "quantity" to p.quantity)
            }
            val result = try {
                com.google.firebase.functions.FirebaseFunctions.getInstance(identity.app, com.woodimension.shared.CloudFunctions.FUNCTIONS_REGION)
                    .getHttpsCallable(com.woodimension.shared.CloudFunctions.SUBMIT_ORDER)
                    .call(
                        mapOf(
                            "clientRequestId" to UUID.randomUUID().toString(), "productId" to productId, "productName" to productName,
                            "design" to designMap, "instructions" to request.customerInstructions, "items" to items,
                        ),
                    ).awaitTask()
            } catch (e: com.google.firebase.functions.FirebaseFunctionsException) {
                return@guarded when (e.code) {
                    com.google.firebase.functions.FirebaseFunctionsException.Code.INVALID_ARGUMENT,
                    com.google.firebase.functions.FirebaseFunctionsException.Code.RESOURCE_EXHAUSTED -> RemoteResult.Rejected(e.message.orEmpty())
                    com.google.firebase.functions.FirebaseFunctionsException.Code.UNAVAILABLE,
                    com.google.firebase.functions.FirebaseFunctionsException.Code.DEADLINE_EXCEEDED -> RemoteResult.Offline
                    else -> RemoteResult.ServerError(e.code.name)
                }
            }
            @Suppress("UNCHECKED_CAST")
            val sent = (result.data as? Map<String, Any?>)?.get("reference") as? String
                ?: return@guarded RemoteResult.ServerError("No reference came back.")
            val doc = db.collection(Collections.ORDERS).document(sent).get(Source.SERVER).await()
            val order = mapOrder(doc, events = eventsFor(uid)[sent].orEmpty())
                ?: return@guarded RemoteResult.ServerError("The order couldn't be read back.")
            return@guarded RemoteResult.Success(order.copy(designId = design.id))
        }
        // One transaction, so it needs a connection: if the phone is offline it fails instead of queueing a request
        // that would be sent later without the customer knowing. It also stamps the customer's "last request"
        // time (the security rules allow one request a minute) and writes the first timeline entry.
        db.runTransaction { tx ->
            val profile = tx.get(userRef)
            val last = profile.getTimestamp("lastOrderAt")
            if (last != null && System.currentTimeMillis() - last.seconds * 1000 < TooSoonMillis) throw TooSoon()
            if (profile.exists()) {
                tx.update(userRef, "lastOrderAt", FieldValue.serverTimestamp())
            } else {
                tx.set(userRef, mapOf("createdAt" to FieldValue.serverTimestamp(), "lastOrderAt" to FieldValue.serverTimestamp()))
            }
            tx.set(
                orderRef,
                mapOf(
                    "schemaVersion" to 1, "reference" to reference, "ownerUid" to uid, "clientRequestId" to UUID.randomUUID().toString(),
                    "status" to "submitted", "productId" to productId, "productName" to productName, "design" to designMap,
                    "instructions" to request.customerInstructions,
                    "createdAt" to FieldValue.serverTimestamp(), "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            tx.set(
                db.collection(Collections.ORDER_EVENTS).document(),
                mapOf(
                    "orderId" to reference, "ownerUid" to uid, "visibility" to "customer", "status" to "submitted",
                    "from" to null, "message" to null, "at" to FieldValue.serverTimestamp(),
                ),
            )
            null
        }.await()

        // What was stored, as the server has it, not what we think we sent.
        val doc = orderRef.get(Source.SERVER).await()
        val order = mapOrder(doc, events = eventsFor(uid)[reference].orEmpty())
            ?: return@guarded RemoteResult.ServerError("The order couldn't be read back.")
        RemoteResult.Success(order.copy(designId = design.id))
    }

    override suspend fun myOrders(): RemoteResult<List<Order>> = guarded {
        val uid = (identity.ensureGuest() as? GuestState.Guest)?.uid ?: return@guarded RemoteResult.Forbidden
        // Straight from the server: offline is an error, not a stale answer dressed up as fresh.
        val docs = identity.firestore.collection(Collections.ORDERS)
            .whereEqualTo("ownerUid", uid)
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .get(Source.SERVER).await()
        val events = eventsFor(uid)
        RemoteResult.Success(docs.documents.mapNotNull { mapOrder(it, events[it.id].orEmpty()) })
    }

    override suspend fun cancel(reference: String): RemoteResult<Unit> = guarded {
        val uid = (identity.ensureGuest() as? GuestState.Guest)?.uid ?: return@guarded RemoteResult.Forbidden
        val db = identity.firestore
        val orderRef = db.collection(Collections.ORDERS).document(reference)
        // One transaction (so it needs a connection): re-reads the order, refuses if Woodimension has moved it on in the
        // meantime, then changes the status and adds the timeline entry together. The rules check all of it again.
        db.runTransaction { tx ->
            val current = tx.get(orderRef)
            val from = current.getString("status")
            if (current.getString("ownerUid") != uid) throw CantCancel("This isn't one of your requests.")
            if (from !in CancellableStatuses) throw CantCancel("Woodimension has already started on this order, so it can't be cancelled here.")
            tx.update(orderRef, mapOf("status" to "cancelled", "updatedAt" to FieldValue.serverTimestamp()))
            tx.set(
                db.collection(Collections.ORDER_EVENTS).document(),
                mapOf(
                    "orderId" to reference, "ownerUid" to uid, "visibility" to "customer", "status" to "cancelled",
                    "from" to from, "message" to "Cancelled by you.", "at" to FieldValue.serverTimestamp(),
                ),
            )
            null
        }.await()
        RemoteResult.Success(Unit)
    }

    /** This guest's customer-visible timeline entries, by order, oldest first. */
    private suspend fun eventsFor(uid: String): Map<String, List<com.woodimension.app.data.model.ProductionEvent>> {
        val docs = identity.firestore.collection(Collections.ORDER_EVENTS)
            .whereEqualTo("ownerUid", uid)
            .whereEqualTo("visibility", "customer")
            .orderBy("at")
            .get(Source.SERVER).await()
        return docs.documents.groupBy({ it.getString("orderId").orEmpty() }) { d ->
            CloudOrderMapper.event(d.data.orEmpty(), ::instant)
        }.mapValues { (_, list) -> list.filterNotNull() }
    }

    private fun mapOrder(doc: DocumentSnapshot, events: List<com.woodimension.app.data.model.ProductionEvent>): Order? {
        val data = doc.data ?: return null
        return CloudOrderMapper.order(doc.id, data, events, ::instant)
    }

    private fun instant(value: Any?): Instant? = (value as? Timestamp)?.let { Instant.ofEpochSecond(it.seconds, it.nanoseconds.toLong()) }

    /** Turns exceptions into the app's [RemoteResult] vocabulary. */
    private suspend fun <T> guarded(block: suspend () -> RemoteResult<T>): RemoteResult<T> = try {
        withTimeout(TimeoutMillis) { block() }
    } catch (e: TimeoutCancellationException) {
        RemoteResult.Offline
    } catch (e: CantCancel) {
        RemoteResult.Rejected(e.message.orEmpty())
    } catch (e: TooSoon) {
        RemoteResult.Rejected("You've just sent a request. Please wait a minute before sending another.")
    } catch (e: FirebaseFirestoreException) {
        when (e.code) {
            FirebaseFirestoreException.Code.UNAVAILABLE, FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> RemoteResult.Offline
            // The rules refused it: the one a customer can hit is the one-a-minute limit, so say that rather than "forbidden".
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                RemoteResult.Rejected("Woodimension couldn't accept this request. If you've just sent one, please wait a minute and try again.")
            else -> RemoteResult.ServerError(e.code.name)
        }
    } catch (e: Exception) {
        RemoteResult.Offline
    }

    private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { c ->
        addOnSuccessListener { c.resume(it) }
        addOnFailureListener { c.resumeWithException(it) }
        addOnCanceledListener { c.cancel() }
    }

    private class TooSoon : RuntimeException()

    /** Woodimension has moved the order on (or it isn't this guest's): shown to the customer as is. */
    private class CantCancel(message: String) : RuntimeException(message)

    private companion object {
        const val TimeoutMillis = 20_000L
        const val TooSoonMillis = 60_000L
        val CancellableStatuses = setOf("submitted", "under_review", "awaiting_customer")
        // 32 characters without 0, O, 1 and I (like the order references the backend's rules expect).
        const val Alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        private val random = SecureRandom()
        fun newReference(): String {
            fun part() = (1..4).map { Alphabet[random.nextInt(Alphabet.length)] }.joinToString("")
            return "WDO-${part()}-${part()}"
        }
    }
}
