package com.woodimension.app.data.cloud

import com.woodimension.app.data.model.Order
import com.woodimension.app.data.model.OrderIssue
import com.woodimension.app.data.model.OrderStage
import com.woodimension.app.data.model.ProductionEvent
import com.woodimension.app.data.remote.WireFormat
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate

/**
 * Turns what the online backend stores (backend/firestore.rules, backend/spec/order-status.json)
 * into the app's own order model. Pure: no Firebase types, so it's unit tested on the JVM.
 *
 * The backend has a few statuses the app's [OrderStage] list doesn't (yet): they're shown as the
 * closest stage, with the server's own words in the message. Nothing is invented: an unknown status
 * makes the order unreadable rather than guessed.
 */
object CloudOrderMapper {
    /** What a customer's own cancel writes on the timeline (app, website and server all use these words). */
    const val CUSTOMER_CANCEL_NOTE = "Cancelled by you."


    /** A backend status as the app shows it: a stage, and sometimes an issue on top of it. */
    data class Shown(val stage: OrderStage?, val issue: OrderIssue?)

    fun shown(statusId: String?): Shown? = when (statusId) {
        "submitted" -> Shown(OrderStage.Submitted, null)
        "under_review" -> Shown(OrderStage.UnderReview, null)
        // Woodimension asked the customer something: still under review, with a "changes requested" note.
        "awaiting_customer" -> Shown(OrderStage.UnderReview, OrderIssue.ChangesRequested)
        "approved" -> Shown(OrderStage.Approved, null)
        "material_preparation" -> Shown(OrderStage.MaterialPreparation, null)
        "engraving" -> Shown(OrderStage.Engraving, null)
        "finishing" -> Shown(OrderStage.Finishing, null)
        "quality_inspection" -> Shown(OrderStage.QualityInspection, null)
        "ready_for_collection" -> Shown(OrderStage.ReadyForCollection, null)
        // The app has no "shipped" stage yet: it's the ready stage, and the message says it's on its way.
        "shipped" -> Shown(OrderStage.ReadyForCollection, null)
        "collected", "completed" -> Shown(OrderStage.Collected, null)
        // These end the order; the stage it ended at comes from its history.
        "declined" -> Shown(null, OrderIssue.Declined)
        "cancelled" -> Shown(null, OrderIssue.Cancelled)
        else -> null
    }

    /** One customer-visible timeline entry from the backend. */
    fun event(data: Map<String, Any?>, toInstant: (Any?) -> Instant?): ProductionEvent? {
        val shown = shown(data["status"] as? String) ?: return null
        return ProductionEvent(
            stage = shown.stage,
            issue = shown.issue,
            at = toInstant(data["at"]) ?: Instant.EPOCH,
            message = (data["message"] as? String).orEmpty(),
        )
    }

    /**
     * @param events the order's customer-visible events, oldest first.
     * @param toInstant converts a Firestore timestamp (or null) to an [Instant].
     */
    fun order(id: String, data: Map<String, Any?>, events: List<ProductionEvent>, toInstant: (Any?) -> Instant?, now: Instant = Instant.now()): Order? {
        val shown = shown(data["status"] as? String) ?: return null
        val submittedAt = toInstant(data["createdAt"]) ?: return null
        @Suppress("UNCHECKED_CAST")
        val designMap = data["design"] as? Map<String, Any?> ?: return null
        val design = WireFormat.designFromJson(JSONObject(designMap))
        // Declined or cancelled: the stage it had reached when it ended.
        val stage = shown.stage ?: events.lastOrNull { it.stage != null && it.issue == null }?.stage ?: OrderStage.Submitted
        val shippedNote = if (data["status"] == "shipped") "Your piece is on its way." else ""
        val tracking = (data["trackingReference"] as? String)?.takeIf { it.isNotBlank() }?.let { "Tracking reference: $it." }.orEmpty()
        // Only Woodimension's own words: the note a customer's cancel leaves on the timeline isn't a message from them.
        val latestMessage = events.lastOrNull { it.message.isNotBlank() && it.message != CUSTOMER_CANCEL_NOTE }?.message
            ?: (data["message"] as? String).orEmpty()
        return Order(
            reference = (data["reference"] as? String) ?: id,
            designId = null,
            design = design,
            productName = (data["productName"] as? String)?.takeIf { it.isNotBlank() } ?: design.name,
            stage = stage,
            issue = shown.issue,
            submittedAt = submittedAt,
            estimatedCollection = (data["estimatedCollection"] as? String)?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
            confirmedPriceCents = (data["priceCents"] as? Number)?.toLong(),
            currency = data["currency"] as? String ?: "EUR",
            customerInstructions = data["instructions"] as? String ?: "",
            message = listOf(latestMessage, shippedNote, tracking).filter { it.isNotBlank() }.joinToString(" "),
            events = events,
            updatedAt = toInstant(data["updatedAt"]) ?: submittedAt,
            lastSyncedAt = now,
            pickupSecret = (data["pickupSecret"] as? String)?.takeIf(com.woodimension.shared.PickupCode::isSecret),
            items = com.woodimension.app.data.model.RequestPieces.fromRaw(data["items"]),
        )
    }

    /** `{"a": {"b": 1}}` as nested maps, for sending a design to a Cloud Function. */
    fun jsonToMap(json: JSONObject): Map<String, Any?> = json.keys().asSequence().associateWith { key ->
        when (val v = json.get(key)) {
            is JSONObject -> jsonToMap(v)
            JSONObject.NULL -> null
            else -> v
        }
    }
}
