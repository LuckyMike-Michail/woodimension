package com.woodimension.studio.data

import com.woodimension.shared.OrderStatus
import java.time.Instant

/** An order as staff see it, built from a Firestore `orders` document. */
data class StudioOrder(
    val reference: String,
    /** Null if the backend has a status this Studio build doesn't know (shown plainly, never guessed). */
    val status: OrderStatus?,
    val statusId: String,
    val ownerUid: String,
    val productName: String,
    val designName: String,
    /** The customer app already sends "Keychain: My tag"; an older or hand-made order may send just "Keychain". */
    /** The engraving text the customer chose. */
    val designText: String,
    /** Product, wood, shape and so on, as `label to value`. */
    val designDetails: List<Pair<String, String>>,
    val instructions: String,
    val priceCents: Long?,
    val currency: String,
    val estimatedCollection: String?,
    val trackingReference: String?,
    val createdAt: Instant?,
    val updatedAt: Instant?,
    val isSample: Boolean,
    /** When it was handed over in person (Handovers), and how: "code" or "checked_without_code". */
    val collectedAt: Instant? = null,
    val handoverMethod: String? = null,
    /** The customer's design, read exactly as the customer app wrote it (null if the order has none). */
    val design: com.woodimension.app.data.model.Design? = null,
    /** A basket's pieces (several designs in one request); empty for one design. */
    val items: List<com.woodimension.app.data.model.RequestPiece> = emptyList(),
) {
    /** Every piece to make: the basket's, or the order's one design. */
    val pieces: List<com.woodimension.app.data.model.RequestPiece>
        get() = items.ifEmpty { listOfNotNull(design?.let { com.woodimension.app.data.model.RequestPiece(it, it.category.id, productName, 1) }) }

    /** Any piece has the customer's own photo (front or back). */
    val hasPhotos: Boolean get() = pieces.any { it.design.hasPhoto || it.design.hasBackPhoto }

    val displayTitle: String get() = if (designName.isBlank() || productName.contains(designName)) productName else "$productName: $designName"

    /** The last four characters of the anonymous customer id, enough to tell customers apart without identifying anyone. */
    val customerTag: String get() = ownerUid.takeLast(4)

    val priceLabel: String?
        get() = priceCents?.let { "${if (currency == "EUR") "€" else "$currency "}${it / 100}.${(it % 100).toString().padStart(2, '0')}" }

    companion object {
        /** [toInstant] converts a Firestore timestamp (or null) to an [Instant]. */
        fun fromMap(id: String, data: Map<String, Any?>, toInstant: (Any?) -> Instant?): StudioOrder {
            val statusId = data["status"] as? String ?: "unknown"
            @Suppress("UNCHECKED_CAST")
            val design = data["design"] as? Map<String, Any?> ?: emptyMap()
            @Suppress("UNCHECKED_CAST")
            val engraving = design["engraving"] as? Map<String, Any?> ?: emptyMap()
            val details = buildList {
                listOf("Product" to "product", "Wood" to "wood", "Shape" to "shape", "Pattern" to "pattern").forEach { (label, key) ->
                    (design[key] as? String)?.takeIf { it.isNotBlank() }?.let { add(label to it.replace('_', ' ').replaceFirstChar(Char::uppercase)) }
                }
                listOf("Font" to "font", "Text size" to "size", "Engraving depth" to "depth").forEach { (label, key) ->
                    (engraving[key] as? String)?.takeIf { it.isNotBlank() }?.let { add(label to it.replace('_', ' ').replaceFirstChar(Char::uppercase)) }
                }
            }
            return StudioOrder(
                reference = (data["reference"] as? String) ?: id,
                status = OrderStatus.fromId(statusId),
                statusId = statusId,
                ownerUid = data["ownerUid"] as? String ?: "",
                productName = (data["productName"] as? String)?.takeIf { it.isNotBlank() } ?: (data["productId"] as? String) ?: "Product",
                designName = design["name"] as? String ?: "Untitled design",
                designText = engraving["text"] as? String ?: "",
                designDetails = details,
                instructions = data["instructions"] as? String ?: "",
                priceCents = (data["priceCents"] as? Number)?.toLong(),
                currency = data["currency"] as? String ?: "EUR",
                estimatedCollection = data["estimatedCollection"] as? String,
                trackingReference = data["trackingReference"] as? String,
                createdAt = toInstant(data["createdAt"]),
                updatedAt = toInstant(data["updatedAt"]),
                isSample = data["sample"] == true,
                collectedAt = toInstant(data["collectedAt"]),
                handoverMethod = data["handover"] as? String,
                design = if (design.isEmpty()) null else runCatching {
                    com.woodimension.app.data.model.DesignWire.fromJson(org.json.JSONObject(design))
                }.getOrNull(),
                items = com.woodimension.app.data.model.RequestPieces.fromRaw(data["items"]),
            )
        }
    }
}

/** One line of an order's history. Internal ones are private staff notes the customer never sees. */
data class TimelineEntry(
    val at: Instant?,
    val title: String,
    val message: String?,
    val internal: Boolean,
)

/** What staff enter when moving an order on. The server re-checks all of it. */
data class StatusInput(
    val priceEuros: String = "",
    val customerMessage: String = "",
    val trackingReference: String = "",
    val estimatedDate: String = "",
    val internalNote: String = "",
)
