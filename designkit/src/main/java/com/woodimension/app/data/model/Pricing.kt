package com.woodimension.app.data.model

import org.json.JSONObject

/**
 * Woodimension's real prices, read from `pricing.json` (designkit/src/main/resources), the one place to change
 * them. The website reads the same file.
 */
object Pricing {
    private val json: JSONObject by lazy {
        val text = Pricing::class.java.getResourceAsStream("/pricing.json")?.bufferedReader()?.use { it.readText() }
        JSONObject(text ?: "{}")
    }

    private fun euros(value: Double): Int = Math.round(value * 100).toInt()

    /** A keychain's price in cents: its size, plus extra for some shapes and for engraving both sides. */
    fun keychainCents(size: KeychainSize, shape: DesignShape, bothSides: Boolean = false): Int {
        val k = json.optJSONObject("keychain") ?: return 0
        val base = euros(k.optJSONObject("sizes")?.optDouble(size.id, 0.0) ?: 0.0)
        val shapeExtra = euros(k.optJSONObject("shapeExtra")?.optDouble(shape.id, 0.0) ?: 0.0)
        val sides = if (bothSides) euros(k.optDouble("bothSidesExtra", 0.0)) else 0
        return base + shapeExtra + sides
    }

    /** The cheapest and dearest keychain, for "€5 – €13" ranges. */
    fun keychainRangeCents(): Pair<Int, Int> {
        val all = KeychainSize.entries.flatMap { size ->
            DesignShape.forCategory(ProductCategory.Keychain).flatMap { shape -> listOf(keychainCents(size, shape, false), keychainCents(size, shape, true)) }
        }
        return (all.minOrNull() ?: 0) to (all.maxOrNull() ?: 0)
    }
}
