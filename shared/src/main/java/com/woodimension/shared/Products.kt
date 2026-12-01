package com.woodimension.shared

/** Where a product is in its life. Only [Published] products are visible to customers. */
enum class ProductStatus(val id: String, val label: String) {
    Draft("draft", "Draft"),
    Published("published", "Published"),
    Archived("archived", "Archived");

    companion object {
        fun fromId(id: String?): ProductStatus? = entries.firstOrNull { it.id == id }
    }
}

enum class ProductAvailability(val id: String, val label: String) {
    MadeToOrder("made_to_order", "Made to order"),
    LimitedEdition("limited_edition", "Limited edition"),
    SoldOut("sold_out", "Sold out");

    companion object {
        fun fromId(id: String?): ProductAvailability? = entries.firstOrNull { it.id == id }
    }
}

/** The product categories the apps know today (the customer app's `ProductCategory` ids, in the same order). */
val ProductCategoryIds: List<Pair<String, String>> = listOf(
    "keychain" to "Keychain",
    "bookmark" to "Bookmark",
    "gaming_decor" to "Gaming decor",
    "phone_stand" to "Phone stand",
    "mini_sign" to "Mini sign",
    "wall_art" to "Wall art",
    "name_stand" to "Name stand",
    "coaster" to "Coaster",
    "photo_frame" to "Photo frame",
    "model_kit" to "Model kit",
    "desk_organiser" to "Desk organiser",
    "christmas_ornament" to "Ornament",
)

/** What staff enter for a product. */
data class ProductDraft(
    val name: String,
    val categoryId: String,
    val summary: String,
    val description: String,
    /** Price range in whole cents. A single price has from == to. */
    val priceFromCents: Long?,
    val priceToCents: Long?,
    val woods: List<String>,
    val dimensions: String,
    val customisations: List<String>,
    val manufacturingDays: Int?,
    val availability: ProductAvailability,
    val editionSize: Int?,
)

sealed interface ProductCheck {
    data object Ok : ProductCheck
    data class Invalid(val message: String) : ProductCheck
}

object ProductRules {
    const val MAX_PRICE_CENTS = 100_000L
    private val categories = ProductCategoryIds.map { it.first }.toSet()

    /** The same checks the Firestore rules make, so Studio can explain a problem before saving. */
    fun check(p: ProductDraft): ProductCheck {
        if (p.name.trim().length !in 2..80) return ProductCheck.Invalid("The name must be 2 to 80 characters.")
        if (p.categoryId !in categories) return ProductCheck.Invalid("Choose a category.")
        if (p.summary.length > 160) return ProductCheck.Invalid("The short description can be at most 160 characters.")
        if (p.description.length > 1500) return ProductCheck.Invalid("The description can be at most 1500 characters.")
        val from = p.priceFromCents
        val to = p.priceToCents
        if (from == null || to == null) return ProductCheck.Invalid("Set the price (or price range).")
        if (from <= 0 || to > MAX_PRICE_CENTS) return ProductCheck.Invalid("Prices must be above zero and at most €${MAX_PRICE_CENTS / 100}.")
        if (to < from) return ProductCheck.Invalid("The highest price can't be below the lowest.")
        if (p.woods.isEmpty() || p.woods.size > 8 || p.woods.any { it.isBlank() || it.length > 32 }) return ProductCheck.Invalid("Choose 1 to 8 woods.")
        if (p.dimensions.length > 120) return ProductCheck.Invalid("Dimensions can be at most 120 characters.")
        if (p.customisations.size > 12 || p.customisations.any { it.isBlank() || it.length > 60 }) return ProductCheck.Invalid("Up to 12 customisation options, each up to 60 characters.")
        val days = p.manufacturingDays
        if (days != null && days !in 1..365) return ProductCheck.Invalid("Manufacturing time must be 1 to 365 days.")
        if (p.availability == ProductAvailability.LimitedEdition) {
            val size = p.editionSize
            if (size == null || size !in 1..100_000) return ProductCheck.Invalid("A limited edition needs a size of at least 1.")
        } else if (p.editionSize != null) {
            return ProductCheck.Invalid("Only a limited edition has an edition size.")
        }
        return ProductCheck.Ok
    }

    /** "€3" or "€3 – €8" from a range in cents. */
    fun priceLabel(fromCents: Long, toCents: Long): String {
        fun euros(c: Long) = if (c % 100 == 0L) "€${c / 100}" else "€${c / 100}.${(c % 100).toString().padStart(2, '0')}"
        return if (fromCents == toCents) euros(fromCents) else "${euros(fromCents)} – ${euros(toCents)}"
    }
}
