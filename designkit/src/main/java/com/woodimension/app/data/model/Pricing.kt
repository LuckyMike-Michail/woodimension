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

    /**
     * Any other product's real price in cents (pricing.json products), plus the photo extra when the customer's own
     * photo is engraved on the front. Null if this shape has no price set (the app then estimates).
     */
    fun productCents(design: Design): Int? {
        val products = json.optJSONObject("products") ?: return null
        if (!products.has(design.shape.id)) return null
        val photo = if (design.hasPhoto) euros(json.optDouble("photoExtra", 0.0)) else 0
        return euros(products.optDouble(design.shape.id, 0.0)) + photo
    }

    /** The cheapest and dearest [category] piece, photo extra included, for "€10 – €13" ranges. Null if none is priced. */
    fun productRangeCents(category: ProductCategory): Pair<Int, Int>? {
        val products = json.optJSONObject("products") ?: return null
        val prices = DesignShape.forCategory(category).filter { products.has(it.id) }.map { euros(products.optDouble(it.id, 0.0)) }
        if (prices.isEmpty()) return null
        val photo = if (category.takesPhoto) euros(json.optDouble("photoExtra", 0.0)) else 0
        return prices.min() to prices.max() + photo
    }

    /** The cheapest and dearest keychain, for "€5 – €13" ranges. */
    fun keychainRangeCents(): Pair<Int, Int> {
        val all = KeychainSize.entries.flatMap { size ->
            DesignShape.forCategory(ProductCategory.Keychain).flatMap { shape -> listOf(keychainCents(size, shape, false), keychainCents(size, shape, true)) }
        }
        return (all.minOrNull() ?: 0) to (all.maxOrNull() ?: 0)
    }
}

/**
 * Discounts and ready times for requests with several pieces (pricing.json: multiPiece, readyDays). Every piece
 * counts, quantities included.
 */
object MultiPiece {
    private val json: JSONObject by lazy {
        val text = MultiPiece::class.java.getResourceAsStream("/pricing.json")?.bufferedReader()?.use { it.readText() }
        JSONObject(text ?: "{}")
    }

    /** The percentage off for [pieces] pieces (0 if none): the highest step reached. */
    fun percentOff(pieces: Int): Int {
        val steps = json.optJSONArray("multiPiece") ?: return 0
        return (0 until steps.length()).mapNotNull { steps.optJSONObject(it) }
            .filter { pieces >= it.optInt("fromPieces", Int.MAX_VALUE) }
            .maxOfOrNull { it.optInt("percentOff", 0) }?.coerceIn(0, 90) ?: 0
    }

    /** The next step up, as (pieces needed, percent off), or null at the top. */
    fun nextStep(pieces: Int): Pair<Int, Int>? {
        val steps = json.optJSONArray("multiPiece") ?: return null
        return (0 until steps.length()).mapNotNull { steps.optJSONObject(it) }
            .map { it.optInt("fromPieces") to it.optInt("percentOff") }
            .filter { (from, _) -> from > pieces }
            .minByOrNull { it.first }
    }

    /** [cents] with the multi-piece discount for [pieces] pieces, rounded to 10 cents. */
    fun discounted(cents: Int, pieces: Int): Int {
        val off = percentOff(pieces)
        if (off == 0) return cents
        return ((cents * (100 - off) / 100.0) / 10.0).roundToLongSafe().toInt() * 10
    }

    /** How many days [pieces] pieces usually take, as (from, to), or null if not set. */
    fun readyDays(pieces: Int): Pair<Int, Int>? {
        val steps = json.optJSONArray("readyDays") ?: return null
        return (0 until steps.length()).mapNotNull { steps.optJSONObject(it) }
            .sortedBy { it.optInt("upToPieces") }
            .firstOrNull { pieces <= it.optInt("upToPieces") }
            ?.let { it.optInt("from") to it.optInt("to") }
    }

    /** "Usually ready in 1–2 days", or null. */
    fun readyLabel(pieces: Int): String? = readyDays(pieces)?.let(::label)

    /** Category ids of the products that take longer (pricing.json slow), e.g. wall art and desk organisers. */
    val slowCategories: Set<String> by lazy {
        val list = json.optJSONObject("slow")?.optJSONArray("categories") ?: return@lazy emptySet()
        (0 until list.length()).map { list.optString(it) }.toSet()
    }

    /** True if [categoryId] takes longer to make. */
    fun isSlow(categoryId: String): Boolean = categoryId in slowCategories

    /**
     * How long [pieces] pieces of these [categoryIds] usually take: the longer of the time for that many pieces and,
     * if any is a slow product, the slow products' time.
     */
    fun readyDays(pieces: Int, categoryIds: Collection<String>): Pair<Int, Int>? {
        val base = readyDays(pieces)
        val slow = json.optJSONObject("slow")
        if (slow == null || categoryIds.none(::isSlow)) return base
        val s = slow.optInt("from") to slow.optInt("to")
        return if (base == null) s else maxOf(base.first, s.first) to maxOf(base.second, s.second)
    }

    /** "Usually ready in 3–5 days" for these pieces, or null. */
    fun readyLabel(pieces: Int, categoryIds: Collection<String>): String? = readyDays(pieces, categoryIds)?.let(::label)

    /**
     * For a request that mixes slow products with others: the note that the slow ones can be ready separately, with
     * the others' own time. Null when there's nothing to split.
     */
    fun separateNote(pieces: List<Pair<String, Int>>): String? {
        val (slow, quick) = pieces.partition { isSlow(it.first) }
        if (slow.isEmpty() || quick.isEmpty()) return null
        val quickLabel = readyLabel(quick.sumOf { it.second })?.replaceFirstChar { it.lowercase() } ?: return null
        return "Wall art and desk organisers take longer, so they can be ready separately: the rest is $quickLabel."
    }

    private fun label(days: Pair<Int, Int>): String {
        val (a, b) = days
        return if (a == b) "Usually ready in $a ${if (a == 1) "day" else "days"}" else "Usually ready in $a–$b days"
    }

    private fun Double.roundToLongSafe(): Long = Math.round(this)
}
