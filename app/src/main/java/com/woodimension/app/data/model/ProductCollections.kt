package com.woodimension.app.data.model

/**
 * An official Woodimension product collection: a set of product types that belong together.
 * Completing one means owning (having registered) one of each.
 *
 * These are catalogue content, defined from the existing product categories. Woodimension can
 * change them, or a future online catalogue can supply them.
 */
data class ProductCollection(
    val id: String,
    val name: String,
    val description: String,
    val categories: Set<ProductCategory>,
    /** Edition shown on passports of products in this collection. */
    val edition: String,
)

/** Progress towards one collection. */
data class CollectionProgress(val collection: ProductCollection, val owned: Set<ProductCategory>) {
    val ownedCount: Int get() = owned.size
    val total: Int get() = collection.categories.size
    val isComplete: Boolean get() = ownedCount >= total
    val fraction: Float get() = if (total == 0) 0f else ownedCount.toFloat() / total
}

object ProductCollections {
    val all: List<ProductCollection> = listOf(
        ProductCollection(
            id = "everyday",
            name = "Everyday Essentials",
            description = "Small pieces that go everywhere with you.",
            categories = setOf(ProductCategory.Keychain, ProductCategory.Bookmark),
            edition = "Everyday Essentials",
        ),
        ProductCollection(
            id = "desk",
            name = "Desk Set",
            description = "Everything for a tidy, personal desk.",
            categories = setOf(ProductCategory.PhoneStand, ProductCategory.DeskOrganiser, ProductCategory.NameStand),
            edition = "Desk Set",
        ),
        ProductCollection(
            id = "home",
            name = "Home & Gifts",
            description = "Pieces for the table, the wall and the tree.",
            categories = setOf(ProductCategory.Coaster, ProductCategory.WallArt, ProductCategory.ChristmasOrnament),
            edition = "Home & Gifts",
        ),
    )

    fun forCategory(category: ProductCategory): ProductCollection? = all.firstOrNull { category in it.categories }

    /** Progress towards every collection, from the products the customer has registered. */
    fun progress(products: List<RegisteredProduct>): List<CollectionProgress> {
        val owned = products.map { it.category }.toSet()
        return all.map { CollectionProgress(it, it.categories intersect owned) }
    }
}
