package com.woodimension.app.data.model

/** Price ranges in the Shop's filter, by a product's starting price in euro. */
enum class PriceBand(val label: String, val range: IntRange) {
    Under5("Under €5", 0..4),
    From5To10("€5 to €10", 5..10),
    From11To20("€11 to €20", 11..20),
    Over20("Over €20", 21..Int.MAX_VALUE),
}

/** Whether a product can be ordered now, is on its way, or isn't being made. */
enum class ShopAvailability(val label: String) {
    AvailableNow("Available now"),
    ComingSoon("Coming soon"),
    NotMadeNow("Sold out or paused");

    companion object {
        fun of(product: CatalogProduct): ShopAvailability = when (product.availability) {
            ProductAvailability.MadeToOrder, ProductAvailability.LimitedEdition, ProductAvailability.Seasonal -> AvailableNow
            ProductAvailability.ComingSoon -> ComingSoon
            ProductAvailability.SoldOut, ProductAvailability.Unavailable -> NotMadeNow
        }
    }
}

enum class ShopSort(val label: String) {
    Featured("Featured first"),
    PriceLow("Price: low to high"),
    PriceHigh("Price: high to low"),
    Name("Name: A to Z"),
}

/** Desk pieces, grouped as one "Desk decor" choice on Home. */
val DeskDecorCategories: Set<ProductCategory> = setOf(
    ProductCategory.GamingDecor, ProductCategory.DeskOrganiser, ProductCategory.PhoneStand, ProductCategory.NameStand,
)

/** A product's starting price in euro: Woodimension's own price when it has one, otherwise its category's. */
val CatalogProduct.startingPriceEuro: Int
    get() = customStartingPriceLabel?.let { Regex("\\d+").find(it)?.value?.toIntOrNull() } ?: category.minPrice

/**
 * What the Shop shows. An empty set means "any". Within one kind (two woods, say) a product needs to match one of
 * them; across kinds it has to match all.
 */
data class ShopFilter(
    val categories: Set<ProductCategory> = emptySet(),
    val prices: Set<PriceBand> = emptySet(),
    val woods: Set<WoodType> = emptySet(),
    val availability: Set<ShopAvailability> = emptySet(),
    val studioOnly: Boolean = false,
    val sort: ShopSort = ShopSort.Featured,
) {
    /** How many choices are narrowing the list (the badge on the Filter button). Sorting doesn't count. */
    val activeCount: Int get() = categories.size + prices.size + woods.size + availability.size + (if (studioOnly) 1 else 0)

    fun matches(product: CatalogProduct, studioReady: Boolean): Boolean =
        (categories.isEmpty() || product.category in categories) &&
            (prices.isEmpty() || prices.any { product.startingPriceEuro in it.range }) &&
            (woods.isEmpty() || product.woods.any { it in woods }) &&
            (availability.isEmpty() || ShopAvailability.of(product) in availability) &&
            (!studioOnly || studioReady)

    fun apply(products: List<CatalogProduct>, studioReady: (CatalogProduct) -> Boolean): List<CatalogProduct> {
        val shown = products.filter { matches(it, studioReady(it)) }
        return when (sort) {
            // Featured first, then what can be ordered now, then the rest, keeping the catalogue's own order.
            ShopSort.Featured -> shown.sortedWith(compareBy({ !it.featured }, { ShopAvailability.of(it).ordinal }))
            ShopSort.PriceLow -> shown.sortedBy { it.startingPriceEuro }
            ShopSort.PriceHigh -> shown.sortedByDescending { it.startingPriceEuro }
            ShopSort.Name -> shown.sortedBy { it.name.lowercase() }
        }
    }

    fun clearedKeepingSort(): ShopFilter = ShopFilter(sort = sort)
}
