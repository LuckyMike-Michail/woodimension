package com.woodimension.app.data.preferences

import android.content.Context
import com.woodimension.app.data.model.RequestPieces
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/** One line of the basket: a saved design and how many of it. */
data class BasketLine(val designId: Long, val quantity: Int = 1)

/**
 * The basket: saved designs to send together as one request (one price, one collection). Kept on this phone only
 * (design ids and quantities); nothing is sent until the customer sends the basket.
 */
class BasketStore(context: Context) {
    private val prefs = context.getSharedPreferences("basket", Context.MODE_PRIVATE)
    private val _lines = MutableStateFlow(read())
    val lines: StateFlow<List<BasketLine>> = _lines.asStateFlow()

    /** Adds [designId] (or one more of it). False if the basket is full. */
    fun add(designId: Long): Boolean {
        val current = _lines.value
        val existing = current.firstOrNull { it.designId == designId }
        if (existing != null) return setQuantity(designId, existing.quantity + 1).let { true }
        if (current.size >= RequestPieces.MAX_PIECES) return false
        write(current + BasketLine(designId))
        return true
    }

    fun setQuantity(designId: Long, quantity: Int) {
        val q = quantity.coerceIn(1, RequestPieces.MAX_QUANTITY)
        write(_lines.value.map { if (it.designId == designId) it.copy(quantity = q) else it })
    }

    fun remove(designId: Long) = write(_lines.value.filterNot { it.designId == designId })

    fun clear() = write(emptyList())

    private fun write(lines: List<BasketLine>) {
        _lines.value = lines
        val json = JSONArray().apply { lines.forEach { put(JSONObject().put("id", it.designId).put("qty", it.quantity)) } }
        prefs.edit().putString("lines", json.toString()).apply()
    }

    private fun read(): List<BasketLine> = runCatching {
        val array = JSONArray(prefs.getString("lines", "[]"))
        (0 until array.length()).map { i -> array.getJSONObject(i).let { BasketLine(it.getLong("id"), it.optInt("qty", 1).coerceIn(1, RequestPieces.MAX_QUANTITY)) } }
    }.getOrDefault(emptyList())
}
