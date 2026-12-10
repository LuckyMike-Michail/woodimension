package com.woodimension.app.data.model

import java.time.Instant
import java.time.LocalDate

/**
 * The normal path of a design from request to collection, in order. Only Woodimension (the
 * server) moves an order along this path; the app never advances it by itself.
 */
enum class OrderStage(val id: String, val label: String, val description: String) {
    Submitted("submitted", "Design submitted", "Your request has been sent to Woodimension."),
    UnderReview("under_review", "Design under review", "Woodimension is checking the design and whether it can be made."),
    Approved("approved", "Design approved", "The design, how it's made and the final price are confirmed."),
    MaterialPreparation("material_preparation", "Material preparation", "The wood is being selected and cut to size."),
    Engraving("engraving", "Laser engraving or cutting", "Your design is being laser engraved and cut."),
    Finishing("finishing", "Sanding and finishing", "Edges are sanded and the surface finished by hand."),
    QualityInspection("quality_inspection", "Quality inspection", "Every detail is checked before it's ready."),
    ReadyForCollection("ready_for_collection", "Ready for collection", "Your piece is ready to collect."),
    Collected("collected", "Collected and completed", "Collected. Enjoy your piece!");

    /** Approved onwards: the request has become a confirmed order. */
    val isConfirmedOrder: Boolean get() = ordinal >= Approved.ordinal

    companion object {
        fun fromId(id: String?): OrderStage? = entries.firstOrNull { it.id == id }
    }
}

/**
 * Something outside the normal path, set by Woodimension. Declined and Cancelled end the
 * order; ChangesRequested and Delayed pause it at its current stage.
 */
enum class OrderIssue(val id: String, val label: String, val ends: Boolean) {
    ChangesRequested("changes_requested", "Changes requested", ends = false),
    Delayed("delayed", "Production delayed", ends = false),
    Declined("declined", "Request declined", ends = true),
    Cancelled("cancelled", "Order cancelled", ends = true);

    companion object {
        fun fromId(id: String?): OrderIssue? = entries.firstOrNull { it.id == id }
    }
}

/**
 * How a request reached Woodimension. Until the online ordering service is set up, release
 * builds send requests by email or as a saved PDF; their tracking can't update by itself.
 */
enum class RequestChannel(val id: String, val label: String) {
    Service("service", "Sent through the app"),
    Email("email", "Sent by email"),
    Pdf("pdf", "Saved as a PDF");

    /** True when Woodimension can't send updates back to the app for this request. */
    val isOffline: Boolean get() = this != Service

    companion object {
        fun fromId(id: String?): RequestChannel = entries.firstOrNull { it.id == id } ?: Service
    }
}

/** How My Orders groups orders. Drafts are saved designs, not orders. */
enum class OrderCategory(val label: String) {
    Drafts("Drafts"),
    AwaitingApproval("Awaiting approval"),
    Active("Active orders"),
    ReadyForCollection("Ready for collection"),
    Completed("Completed"),
    Closed("Cancelled or declined"),
}

/** One confirmed step in an order's history, as reported by Woodimension. */
data class ProductionEvent(
    val stage: OrderStage?,
    val issue: OrderIssue?,
    val at: Instant,
    /** Optional message from Woodimension shown on the timeline. */
    val message: String = "",
)

/**
 * A manufacturing request or order, as last received from Woodimension's ordering service and
 * cached on the phone so it can be read offline.
 *
 * A request becomes an order only when Woodimension approves it ([OrderStage.Approved]); the
 * app never confirms an order or a price by itself.
 */
data class Order(
    val localId: Long = 0,
    /** Woodimension's order reference, e.g. "WDO-7F3K-92QD". Issued by the server. */
    val reference: String,
    /** The local design this was requested from, if it's still on the phone. */
    val designId: Long?,
    /** The design exactly as it was sent (the server keeps its own copy). */
    val design: Design,
    val productName: String,
    val stage: OrderStage,
    val issue: OrderIssue? = null,
    val submittedAt: Instant,
    val estimatedCollection: LocalDate? = null,
    /** Final price in cents, once Woodimension has confirmed it. */
    val confirmedPriceCents: Long? = null,
    val currency: String = "EUR",
    val customerInstructions: String = "",
    /** Latest message from Woodimension, if any. */
    val message: String = "",
    val events: List<ProductionEvent> = emptyList(),
    /** When Woodimension last changed this order. */
    val updatedAt: Instant = submittedAt,
    /** When the phone last fetched it from the ordering service. */
    val lastSyncedAt: Instant? = null,
    /** Example order from the demo build's sample service. Never real, never counts for badges. */
    val isSample: Boolean = false,
    /** The stage the customer last looked at, to animate only real changes since then. */
    val lastSeenStage: OrderStage? = null,
    /** How the request was sent (by email or as a PDF while the online service isn't set up). */
    val sentVia: RequestChannel = RequestChannel.Service,
    /** The one-time pickup secret Woodimension gives an order that's ready to collect (in its QR code only). */
    val pickupSecret: String? = null,
    /** A basket's pieces (one request, several designs). Empty for a single design: see [pieces]. */
    val items: List<RequestPiece> = emptyList(),
) {
    /** Every piece in this order: the basket's, or just its one design. */
    val pieces: List<RequestPiece> get() = items.ifEmpty { listOf(RequestPiece(design, design.category.id, productName, 1)) }

    /** How many pieces in all (quantities included). */
    val pieceCount: Int get() = pieces.sumOf { it.quantity }

    /** Any piece has the customer's own photo (front or back). */
    val hasPhotos: Boolean get() = pieces.any { it.design.hasPhoto || it.design.hasBackPhoto }

    val category: OrderCategory
        get() = when {
            issue?.ends == true -> OrderCategory.Closed
            stage == OrderStage.Collected -> OrderCategory.Completed
            stage == OrderStage.ReadyForCollection -> OrderCategory.ReadyForCollection
            !stage.isConfirmedOrder -> OrderCategory.AwaitingApproval
            else -> OrderCategory.Active
        }

    val isConfirmedOrder: Boolean get() = stage.isConfirmedOrder && issue?.ends != true

    /**
     * The customer can withdraw a request that was sent online until Woodimension approves it (the server enforces
     * the same: submitted, under review, or waiting for the customer). Never a sample, and never one sent as a PDF.
     */
    val canCancel: Boolean
        get() = sentVia == RequestChannel.Service && !isSample && issue?.ends != true &&
            (stage == OrderStage.Submitted || stage == OrderStage.UnderReview)

    /** "€12.00", or null until Woodimension confirms the price. */
    val confirmedPriceLabel: String?
        get() = confirmedPriceCents?.let { cents ->
            val symbol = if (currency == "EUR") "€" else "$currency "
            "$symbol${cents / 100}.${(cents % 100).toString().padStart(2, '0')}"
        }

    /** Older than this, the cached copy is shown as possibly out of date. */
    fun isStale(now: Instant, maxAgeHours: Long = 12): Boolean =
        lastSyncedAt == null || lastSyncedAt.isBefore(now.minusSeconds(maxAgeHours * 3600))

    companion object {
        /** Stages shown on the segmented progress bar, in order. */
        val trackedStages: List<OrderStage> = OrderStage.entries
    }
}

/**
 * What the customer sends to request manufacturing: the design, its reference and optional
 * instructions. No name, address, school or date of birth; the ordering service identifies the
 * customer by an anonymous account token instead (see docs/api/API_CONTRACT.md).
 */
data class ManufacturingRequest(
    val design: Design,
    val productId: String?,
    val customerInstructions: String,
    /** A basket: every piece, the first being [design]. Empty for one design on its own. */
    val basket: List<RequestPiece> = emptyList(),
) {
    /** Every piece in the request. */
    val pieces: List<RequestPiece>
        get() = basket.ifEmpty { listOf(RequestPiece(design, productId ?: design.category.id, RequestPieces.productNameFor(design), 1)) }

    /** More than one design, or more than one of it: sent with its list of pieces. */
    val isBasket: Boolean get() = pieces.size > 1 || pieces.any { it.quantity > 1 }

    companion object {
        const val MAX_INSTRUCTIONS = 300
    }
}
