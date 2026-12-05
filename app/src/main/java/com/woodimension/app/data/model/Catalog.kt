package com.woodimension.app.data.model

import androidx.annotation.DrawableRes


/**
 * Where a product photograph comes from.
 *
 * - [Resource]: a photo bundled in the app (res/drawable).
 * - [Remote]: a photo from Woodimension's servers. Reserved for a future online catalogue: the
 *   app has no image downloader yet, so these show the placeholder artwork for now.
 * - [None]: no photograph yet; the placeholder artwork is shown, labelled as such.
 */
sealed interface ProductImageSource {
    data class Resource(@param:DrawableRes val resId: Int) : ProductImageSource
    data class Remote(val url: String) : ProductImageSource
    data object None : ProductImageSource

    /** True when a real photograph is shown (not placeholder artwork). */
    val isPhotograph: Boolean get() = this is Resource
}

/** Whether a product can be ordered. Ordering itself isn't available in the app yet. */
enum class ProductAvailability(val label: String, val description: String) {
    MadeToOrder("Made to order", "Each piece is cut and engraved after it's ordered."),
    LimitedEdition("Limited edition", "Only a limited number are made."),
    SoldOut("Sold out", "All of this edition has been made and sold."),
    Seasonal("Seasonal", "Made for a particular time of year."),
    ComingSoon("Coming soon", "Not available yet."),
    Unavailable("Not available", "Not being made at the moment."),
}

/**
 * A product in the catalogue.
 *
 * Only publish facts Woodimension has confirmed: [dimensions] stays null until real
 * measurements are available (the app then says they aren't published yet), and [image]
 * stays [ProductImageSource.None] until there is a real photograph.
 */
data class CatalogProduct(
    val id: String,
    val category: ProductCategory,
    val name: String,
    val tagline: String,
    val description: String,
    val personalisationOptions: List<String>,
    val woods: List<WoodType> = listOf(WoodType.Birch, WoodType.Spruce),
    val featured: Boolean = false,
    val image: ProductImageSource = ProductImageSource.None,
    /** Confirmed size, e.g. "60 × 38 × 3 mm". Null while not published. */
    val dimensions: String? = null,
    val availability: ProductAvailability = ProductAvailability.MadeToOrder,
    /** Woodimension's own price for this product (from the online catalogue), instead of the category's range. */
    val customPriceLabel: String? = null,
    val customStartingPriceLabel: String? = null,
) {
    val priceLabel: String get() = customPriceLabel ?: category.priceLabel
    val startingPriceLabel: String get() = customStartingPriceLabel ?: category.startingPriceLabel

    /** Woods this product is made in now, and ones that are on the way. */
    val availableWoods: List<WoodType> get() = woods.filter { it.isAvailable }
    val upcomingWoods: List<WoodType> get() = woods.filterNot { it.isAvailable }

    /** "Birch" or "Birch (spruce coming soon)". */
    val materialsLabel: String
        get() = buildString {
            append(availableWoods.joinToString { it.displayName }.ifEmpty { "To be confirmed" })
            if (upcomingWoods.isNotEmpty()) {
                append(" (")
                append(upcomingWoods.joinToString { it.displayName.lowercase() })
                append(" coming soon)")
            }
        }

    val dimensionsLabel: String get() = dimensions ?: "Not published yet"
}

data class Announcement(
    val id: String,
    val title: String,
    val tag: String,
    val summary: String,
    val body: String,
    val featured: Boolean = false,
)

enum class LabsStatus(val label: String) {
    Testing("Testing"),
    Prototype("Prototype"),
    Exploring("Exploring"),
    Planned("Planned"),
}

data class LabsProject(
    val id: String,
    val title: String,
    val status: LabsStatus,
    val summary: String,
    val details: String,
)

data class WoodLibraryEntry(
    val id: String,
    val name: String,
    val botanicalName: String,
    val availability: WoodAvailability,
    val appearance: String,
    val texture: String,
    val durability: String,
    val care: String,
    val funFact: String,
    /** ARGB colours used to draw the wood swatch. */
    val baseColor: Long,
    val grainColor: Long,
)

data class CareGuide(
    val id: String,
    val title: String,
    val summary: String,
    val minutes: Int,
    val steps: List<String>,
)
