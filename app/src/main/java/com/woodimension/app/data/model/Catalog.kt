package com.woodimension.app.data.model

import androidx.annotation.DrawableRes

/**
 * Product families sold by Woodimension.
 *
 * [codePrefix] is the two-letter segment used on printed certificates (WD-**BK**-7X92).
 * Prices are indicative euro ranges; [priceSuffix] covers items sold per piece.
 */
enum class ProductCategory(
    val id: String,
    val codePrefix: String,
    val displayName: String,
    val shortName: String,
    val minPrice: Int,
    val maxPrice: Int,
    val priceSuffix: String = "",
) {
    Keychain("keychain", "KC", "Personalised wooden keychains", "Keychain", 3, 8),
    Bookmark("bookmark", "BK", "Engraved wooden bookmarks", "Bookmark", 3, 6),
    GamingDecor("gaming_decor", "GD", "Gaming desk decorations", "Gaming decor", 8, 18),
    PhoneStand("phone_stand", "PS", "Wooden phone stands", "Phone stand", 7, 12),
    MiniSign("mini_sign", "MS", "Miniature personalised signs", "Mini sign", 6, 12),
    WallArt("wall_art", "WA", "Layered 3D wall art", "Wall art", 15, 30),
    NameStand("name_stand", "NS", "Personalised name stands", "Name stand", 8, 15),
    Coaster("coaster", "CO", "Personalised wooden coasters", "Coaster", 4, 6, priceSuffix = " each"),
    PhotoFrame("photo_frame", "PF", "Custom wooden photo frames", "Photo frame", 8, 18),
    ModelKit("model_kit", "MK", "Wooden 3D model kits", "Model kit", 10, 25),
    DeskOrganiser("desk_organiser", "DO", "Wooden desk organisers", "Desk organiser", 8, 15),
    ChristmasOrnament("christmas_ornament", "XO", "Personalised Christmas ornaments", "Ornament", 3, 7);

    val priceLabel: String get() = "€$minPrice – €$maxPrice$priceSuffix"

    companion object {
        fun fromId(id: String): ProductCategory? = entries.firstOrNull { it.id == id }
        fun fromCodePrefix(prefix: String): ProductCategory? = entries.firstOrNull { it.codePrefix == prefix }
    }
}

enum class WoodAvailability { Available, ComingSoon, LibraryOnly }

/** Woods that can be selected for products and designs. */
enum class WoodType(val id: String, val displayName: String, val availability: WoodAvailability) {
    Birch("birch", "Birch", WoodAvailability.Available),
    Spruce("spruce", "Spruce", WoodAvailability.ComingSoon);

    val isAvailable: Boolean get() = availability == WoodAvailability.Available

    companion object {
        fun fromId(id: String): WoodType = entries.firstOrNull { it.id == id } ?: Birch
    }
}

/**
 * A product in the catalogue.
 *
 * [imageRes] is null while placeholder artwork is used. To use an official photograph,
 * add the image to res/drawable and set [imageRes] in SampleCatalog.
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
    @param:DrawableRes val imageRes: Int? = null,
) {
    val priceLabel: String get() = category.priceLabel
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
