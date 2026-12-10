package com.woodimension.app.data.model

import org.json.JSONArray
import org.json.JSONObject

/**
 * One piece in a request: a design, its product, and how many of it. A basket sends several in one request (one
 * price, one collection), stored as the order's `items`; the first piece is also kept in the order's `design`, so
 * older apps and Studio versions still see it. Read the same way by the app and Woodimension Studio.
 */
data class RequestPiece(val design: Design, val productId: String, val productName: String, val quantity: Int = 1)

object RequestPieces {
    /** Most different pieces in one request, and most of one piece. The security rules allow no more. */
    const val MAX_PIECES = 10
    const val MAX_QUANTITY = 20

    fun productNameFor(design: Design): String = "${design.category.shortName}: ${design.name}"

    /** The order's name for a basket: "3 pieces: Keychain, Ornament, Name stand" (at most 120 characters). */
    fun orderName(pieces: List<RequestPiece>): String {
        if (pieces.size == 1 && pieces[0].quantity == 1) return pieces[0].productName.take(120)
        val count = pieces.sumOf { it.quantity }
        val kinds = pieces.map { it.design.category.shortName }.distinct().joinToString(", ")
        return "$count pieces: $kinds".take(120)
    }

    fun toJson(pieces: List<RequestPiece>): JSONArray = JSONArray().apply {
        pieces.forEach { p ->
            put(
                JSONObject().apply {
                    put("productId", p.productId)
                    put("productName", p.productName)
                    put("design", DesignWire.toJson(p.design))
                    put("quantity", p.quantity)
                },
            )
        }
    }

    fun fromJson(array: JSONArray?): List<RequestPiece> {
        if (array == null) return emptyList()
        return (0 until minOf(array.length(), MAX_PIECES)).mapNotNull { i ->
            val o = array.optJSONObject(i) ?: return@mapNotNull null
            val design = DesignWire.fromJson(o.optJSONObject("design") ?: return@mapNotNull null)
            RequestPiece(
                design = design,
                productId = o.optString("productId").ifEmpty { design.category.id },
                productName = o.optString("productName").ifEmpty { productNameFor(design) },
                quantity = o.optInt("quantity", 1).coerceIn(1, MAX_QUANTITY),
            )
        }
    }

    /** From a stored order's `items` (Firestore hands over lists of maps). */
    fun fromRaw(raw: Any?): List<RequestPiece> {
        val list = raw as? List<*> ?: return emptyList()
        return fromJson(JSONArray(list.map { (it as? Map<*, *>)?.let { m -> JSONObject(m) } ?: JSONObject() }))
    }
}
