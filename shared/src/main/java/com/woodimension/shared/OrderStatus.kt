package com.woodimension.shared

/**
 * Every order status, in the order an order normally moves through them. Mirrors
 * backend/spec/order-status.json, which the Cloud Functions read; a unit test fails if the two
 * differ. The ids of the first nine match the customer app's existing `OrderStage` ids, so
 * orders and backups made before the backend existed stay valid.
 */
enum class OrderStatus(
    val id: String,
    val label: String,
    val group: StatusGroup,
    val customerCanCancel: Boolean,
) {
    Submitted("submitted", "Request submitted", StatusGroup.Request, true),
    UnderReview("under_review", "Under review", StatusGroup.Request, true),
    AwaitingCustomer("awaiting_customer", "Awaiting customer confirmation", StatusGroup.Request, true),
    Approved("approved", "Approved", StatusGroup.Order, false),
    MaterialPreparation("material_preparation", "Preparing materials", StatusGroup.Manufacturing, false),
    Engraving("engraving", "In manufacturing: laser engraving or cutting", StatusGroup.Manufacturing, false),
    Finishing("finishing", "In manufacturing: sanding and finishing", StatusGroup.Manufacturing, false),
    QualityInspection("quality_inspection", "Quality inspection", StatusGroup.Manufacturing, false),
    ReadyForCollection("ready_for_collection", "Ready for collection or shipping", StatusGroup.Delivery, false),
    Shipped("shipped", "Shipped", StatusGroup.Delivery, false),
    Collected("collected", "Collected and completed", StatusGroup.Done, false),
    Completed("completed", "Completed", StatusGroup.Done, false),
    Declined("declined", "Request declined", StatusGroup.Ended, false),
    Cancelled("cancelled", "Order cancelled", StatusGroup.Ended, false);

    /** The statuses an order may move to from here (empty once it has ended). */
    val next: Set<OrderStatus> get() = transitions.getValue(this)

    val isEnded: Boolean get() = next.isEmpty()

    fun canMoveTo(to: OrderStatus): Boolean = to in next

    companion object {
        fun fromId(id: String?): OrderStatus? = entries.firstOrNull { it.id == id }

        private val transitions: Map<OrderStatus, Set<OrderStatus>> = mapOf(
            Submitted to setOf(UnderReview, Declined, Cancelled),
            UnderReview to setOf(AwaitingCustomer, Approved, Declined, Cancelled),
            AwaitingCustomer to setOf(UnderReview, Declined, Cancelled),
            Approved to setOf(MaterialPreparation, Cancelled),
            MaterialPreparation to setOf(Engraving, Cancelled),
            Engraving to setOf(Finishing, MaterialPreparation, Cancelled),
            Finishing to setOf(QualityInspection, Engraving, Cancelled),
            QualityInspection to setOf(ReadyForCollection, Finishing, Cancelled),
            ReadyForCollection to setOf(Collected, Shipped, QualityInspection, Cancelled),
            Shipped to setOf(Completed),
            Collected to emptySet(),
            Completed to emptySet(),
            Declined to emptySet(),
            Cancelled to emptySet(),
        )
    }
}

enum class StatusGroup { Request, Order, Manufacturing, Delivery, Done, Ended }

/** What staff supply with a status change. The server re-checks all of this. */
data class StatusChange(
    val priceCents: Long? = null,
    val currency: String? = null,
    val customerMessage: String? = null,
    val trackingReference: String? = null,
    /** `YYYY-MM-DD`. */
    val estimatedDate: String? = null,
    val internalNote: String? = null,
)

sealed interface StatusCheck {
    data object Ok : StatusCheck
    data class Invalid(val message: String) : StatusCheck
}

/** A detail staff must supply when moving an order to a status. */
enum class RequiredInput { Price, CustomerMessage, TrackingReference }

object OrderRules {
    /** What the server will insist on when moving an order to [to] (same as backend/spec/order-status.json). */
    fun requiredInputs(to: OrderStatus): Set<RequiredInput> = when (to) {
        OrderStatus.Approved -> setOf(RequiredInput.Price)
        OrderStatus.AwaitingCustomer, OrderStatus.Declined, OrderStatus.Cancelled -> setOf(RequiredInput.CustomerMessage)
        OrderStatus.Shipped -> setOf(RequiredInput.TrackingReference)
        else -> emptySet()
    }

    private val isoDate = Regex("""^\d{4}-\d{2}-\d{2}$""")

    /**
     * The same checks the Cloud Function makes before changing an order, so Studio can explain
     * a problem before it sends the request. The server's answer is the one that counts.
     */
    fun check(from: OrderStatus, to: OrderStatus, change: StatusChange): StatusCheck {
        if (!from.canMoveTo(to)) return StatusCheck.Invalid("An order can't move from ${from.id} to ${to.id}.")
        when (to) {
            OrderStatus.Approved -> {
                val cents = change.priceCents
                if (cents == null || cents <= 0 || cents > MAX_PRICE_CENTS) return StatusCheck.Invalid("A price in whole cents is required to approve.")
                if (change.currency != "EUR") return StatusCheck.Invalid("Currency must be EUR.")
            }
            OrderStatus.AwaitingCustomer, OrderStatus.Declined, OrderStatus.Cancelled ->
                if (!validText(change.customerMessage, 500)) return StatusCheck.Invalid("A message for the customer is required.")
            OrderStatus.Shipped ->
                if (!validText(change.trackingReference, 80)) return StatusCheck.Invalid("A delivery tracking reference is required.")
            else -> Unit
        }
        if (change.customerMessage != null && !validText(change.customerMessage, 500)) return StatusCheck.Invalid("The customer message must be 1 to 500 characters.")
        if (change.internalNote != null && !validText(change.internalNote, 1000)) return StatusCheck.Invalid("The internal note must be 1 to 1000 characters.")
        if (change.estimatedDate != null && !(isoDate.matches(change.estimatedDate) && realDate(change.estimatedDate))) {
            return StatusCheck.Invalid("The estimated date must look like 2026-12-01.")
        }
        if (change.priceCents != null && to != OrderStatus.Approved) return StatusCheck.Invalid("A price can only be set when approving.")
        return StatusCheck.Ok
    }

    const val MAX_PRICE_CENTS = 10_000_000L

    private fun validText(value: String?, max: Int) = value != null && value.isNotBlank() && value.length <= max

    private fun realDate(value: String): Boolean = runCatching { java.time.LocalDate.parse(value) }.isSuccess
}
