package com.woodimension.studio.data

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.FieldValue
import com.woodimension.shared.Collections
import com.woodimension.shared.OrderRules
import com.woodimension.shared.OrderStatus
import com.woodimension.shared.RequiredInput
import com.woodimension.shared.StatusChange
import com.woodimension.shared.StatusCheck
import com.woodimension.studio.cloud.StudioCloud
import com.woodimension.studio.cloud.await
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import java.math.BigDecimal
import java.time.Instant

sealed interface ActionResult {
    data object Done : ActionResult
    data class Problem(val message: String) : ActionResult
}

/** Reads orders live from the backend and changes their status through checked transactions (the security rules re-check every move). */
class OrdersRepository(private val cloud: StudioCloud) {

    /**
     * The most recently changed [limit] orders, plus EVERY order still waiting for a decision however old it is, so
     * paging can never hide a request that needs attention. Newest change first.
     */
    fun orders(limit: Long = PAGE_SIZE): Flow<Loadable<List<StudioOrder>>> = callbackFlow {
        var recent: List<StudioOrder>? = null
        var waiting: List<StudioOrder>? = null
        fun emit() {
            val r = recent ?: return
            val w = waiting ?: return
            trySend(Loadable.Loaded(mergeNewestFirst(r, w)))
        }
        val col = cloud.firestore.collection(Collections.ORDERS)
        val recentReg = col.orderBy("updatedAt", Query.Direction.DESCENDING).limit(limit)
            .addSnapshotListener { snapshot, error ->
                if (error != null) trySend(Loadable.Failed(describe(error)))
                else if (snapshot != null) { recent = snapshot.documents.mapNotNull { it.toOrder() }; emit() }
            }
        val waitingReg = col.whereIn("status", WAITING_STATUSES)
            .addSnapshotListener { snapshot, error ->
                if (error != null) trySend(Loadable.Failed(describe(error)))
                else if (snapshot != null) { waiting = snapshot.documents.mapNotNull { it.toOrder() }; emit() }
            }
        awaitClose { recentReg.remove(); waitingReg.remove() }
    }

    /** The customer-visible events and the private notes for one order, newest last. */
    fun timeline(reference: String): Flow<Loadable<List<TimelineEntry>>> {
        val events = callbackFlow<Loadable<List<TimelineEntry>>> {
            val registration = cloud.firestore.collection(Collections.ORDER_EVENTS).whereEqualTo("orderId", reference).orderBy("at")
                .addSnapshotListener { snapshot, error ->
                    if (error != null) trySend(Loadable.Failed(describe(error)))
                    else if (snapshot != null) trySend(Loadable.Loaded(snapshot.documents.map { d ->
                        val status = OrderStatus.fromId(d.getString("status"))
                        TimelineEntry(d.getTimestamp("at")?.toInstant(), (status?.label ?: d.getString("status") ?: "Update"), d.getString("message"), internal = false)
                    }))
                }
            awaitClose { registration.remove() }
        }
        val notes = callbackFlow<Loadable<List<TimelineEntry>>> {
            val registration = cloud.firestore.collection(Collections.ORDER_NOTES).whereEqualTo("orderId", reference).orderBy("at")
                .addSnapshotListener { snapshot, error ->
                    if (error != null) trySend(Loadable.Failed(describe(error)))
                    else if (snapshot != null) trySend(Loadable.Loaded(snapshot.documents.map { d ->
                        TimelineEntry(d.getTimestamp("at")?.toInstant(), "Internal note", d.getString("text"), internal = true)
                    }))
                }
            awaitClose { registration.remove() }
        }
        return combine(events, notes) { e, n ->
            when {
                e is Loadable.Failed -> e
                n is Loadable.Failed -> n
                e is Loadable.Loaded && n is Loadable.Loaded -> Loadable.Loaded((e.value + n.value).sortedBy { it.at ?: Instant.EPOCH })
                else -> Loadable.Loading
            }
        }
    }

    /**
     * Moves an order to [to]. Checked here first (so Studio can explain a problem straight away), then written
     * in one transaction that the Firestore security rules check again (the same status table as
     * backend/spec/order-status.json).
     */
    suspend fun setStatus(order: StudioOrder, to: OrderStatus, input: StatusInput): ActionResult {
        val from = order.status ?: return ActionResult.Problem("This order has a status Studio doesn't know (${order.statusId}).")
        val date = input.estimatedDate.trim().takeIf { it.isNotEmpty() }
        val storedDate = if (date == null) null else parseIrishDate(date) ?: return ActionResult.Problem("Enter the date like 12-12-2026 (day-month-year).")
        val cents = if (RequiredInput.Price in OrderRules.requiredInputs(to)) parseEuros(input.priceEuros) ?: return ActionResult.Problem("Enter a price like 6.50.") else null
        val change = StatusChange(
            priceCents = cents,
            currency = if (cents != null) "EUR" else null,
            customerMessage = input.customerMessage.trim().takeIf { it.isNotEmpty() },
            trackingReference = input.trackingReference.trim().takeIf { it.isNotEmpty() },
            estimatedDate = storedDate,
            internalNote = input.internalNote.trim().takeIf { it.isNotEmpty() },
        )
        (OrderRules.check(from, to, change) as? StatusCheck.Invalid)?.let { return ActionResult.Problem(it.message) }
        if (from == OrderStatus.ReadyForCollection && to == OrderStatus.Collected) {
            return ActionResult.Problem("Hand it over in Handovers: scan the customer's pickup code and check the piece with them first.")
        }
        val staffUid = cloud.auth.currentUser?.uid ?: return ActionResult.Problem("You're signed out. Please sign in again.")
        return try {
            val db = cloud.firestore
            // One transaction (so it needs a connection: nothing is queued to be sent later), which first checks
            // that nobody changed the order since this screen loaded, then writes the order, the customer-visible
            // timeline entry, any private note and the audit entry together. The security rules check every move.
            db.runTransaction { tx ->
                val orderRef = db.collection(Collections.ORDERS).document(order.reference)
                val current = tx.get(orderRef).getString("status")
                if (current != from.id) throw IllegalStateException("This order was just changed (now \"$current\"). Go back and open it again.")
                val update = buildMap<String, Any?> {
                    put("status", to.id)
                    put("updatedAt", FieldValue.serverTimestamp())
                    put("updatedBy", staffUid)
                    change.priceCents?.let { put("priceCents", it); put("currency", "EUR") }
                    change.estimatedDate?.let { put("estimatedCollection", it) }
                    change.trackingReference?.let { put("trackingReference", it) }
                    change.customerMessage?.let { put("message", it) }
                    // The one-time code the customer shows at pickup (the security rules require a new one here).
                    if (to == OrderStatus.ReadyForCollection) put("pickupSecret", com.woodimension.shared.PickupCode.newSecret(java.security.SecureRandom()))
                }
                tx.update(orderRef, update)
                tx.set(
                    db.collection(Collections.ORDER_EVENTS).document(),
                    mapOf(
                        "orderId" to order.reference, "ownerUid" to order.ownerUid, "visibility" to "customer",
                        "status" to to.id, "from" to from.id, "message" to change.customerMessage, "at" to FieldValue.serverTimestamp(),
                    ),
                )
                change.internalNote?.let { note ->
                    tx.set(
                        db.collection(Collections.ORDER_NOTES).document(),
                        mapOf("orderId" to order.reference, "text" to note, "by" to staffUid, "at" to FieldValue.serverTimestamp()),
                    )
                }
                tx.set(
                    db.collection(Collections.ADMIN_AUDIT_LOGS).document(),
                    mapOf("action" to "order.status", "by" to staffUid, "orderId" to order.reference, "from" to from.id, "to" to to.id, "at" to FieldValue.serverTimestamp()),
                )
                null
            }.await()
            ActionResult.Done
        } catch (e: FirebaseFirestoreException) {
            ActionResult.Problem(
                when (e.code) {
                    FirebaseFirestoreException.Code.PERMISSION_DENIED -> "Not allowed: the server refused this change."
                    FirebaseFirestoreException.Code.UNAVAILABLE -> "Couldn't reach the backend. Nothing was changed."
                    else -> e.message?.take(160) ?: "The server refused the change."
                },
            )
        } catch (e: Exception) {
            ActionResult.Problem(e.cause?.message ?: e.message?.take(160) ?: "Couldn't change the order.")
        }
    }

    private fun DocumentSnapshot.toOrder(): StudioOrder? {
        val data = data ?: return null
        return StudioOrder.fromMap(id, data) { (it as? Timestamp)?.toInstant() }
    }

    private fun Timestamp.toInstant(): Instant = Instant.ofEpochSecond(seconds, nanoseconds.toLong())

    private fun describe(e: Exception): String = when ((e as? FirebaseFirestoreException)?.code) {
        FirebaseFirestoreException.Code.PERMISSION_DENIED -> "You don't have permission to read this."
        FirebaseFirestoreException.Code.UNAVAILABLE -> "Couldn't reach the backend. Check the connection."
        else -> e.message?.take(140) ?: "Couldn't load."
    }

    companion object {
        const val PAGE_SIZE = 50L
        /** The request statuses that wait on Woodimension (the same as the Needs attention filter). */
        val WAITING_STATUSES: List<String> = com.woodimension.shared.OrderStatus.entries.filter { it.group == com.woodimension.shared.StatusGroup.Request }.map { it.id }

        /** Both lists together, each order once, newest change first (orders without a time last). */
        fun mergeNewestFirst(a: List<StudioOrder>, b: List<StudioOrder>): List<StudioOrder> =
            (a + b).distinctBy { it.reference }.sortedByDescending { it.updatedAt?.toEpochMilli() ?: Long.MIN_VALUE }

        /**
         * A collection date the way people write it in Ireland, day first: "12-12-2026" (also "12/12/2026" or
         * "12.12.2026", and "5-3-2026"). Returns the stored form "2026-12-12", or null if it isn't a real date.
         * A year-first "2026-12-12" is still accepted, since it can't be mistaken for anything else.
         */
        fun parseIrishDate(text: String): String? {
            val t = text.trim()
            val day: Int; val month: Int; val year: Int
            val dayFirst = Regex("""^(\d{1,2})[-/.](\d{1,2})[-/.](\d{4})$""").matchEntire(t)
            val yearFirst = Regex("""^(\d{4})-(\d{1,2})-(\d{1,2})$""").matchEntire(t)
            when {
                dayFirst != null -> { day = dayFirst.groupValues[1].toInt(); month = dayFirst.groupValues[2].toInt(); year = dayFirst.groupValues[3].toInt() }
                yearFirst != null -> { year = yearFirst.groupValues[1].toInt(); month = yearFirst.groupValues[2].toInt(); day = yearFirst.groupValues[3].toInt() }
                else -> return null
            }
            return runCatching { java.time.LocalDate.of(year, month, day).toString() }.getOrNull()
        }

        /** The stored "2026-12-12" shown as "12-12-2026"; anything else is shown as it is. */
        fun showIrishDate(stored: String): String =
            Regex("""^(\d{4})-(\d{2})-(\d{2})$""").matchEntire(stored)?.let { "${it.groupValues[3]}-${it.groupValues[2]}-${it.groupValues[1]}" } ?: stored

        /** "6.50" or "6,5" to 650; null if it isn't a sensible euro amount. */
        fun parseEuros(text: String): Long? {
            val t = text.trim().replace(',', '.')
            if (!Regex("""^\d{1,6}(\.\d{1,2})?$""").matches(t)) return null
            return BigDecimal(t).movePointRight(2).toLong().takeIf { it > 0 }
        }
    }
}
