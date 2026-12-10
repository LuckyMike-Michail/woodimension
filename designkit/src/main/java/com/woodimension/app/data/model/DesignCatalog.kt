package com.woodimension.app.data.model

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
    Keychain("keychain", "KC", "Personalised wooden keychains", "Keychain", 5, 13),
    Bookmark("bookmark", "BK", "Engraved wooden bookmarks", "Bookmark", 3, 6),
    GamingDecor("gaming_decor", "GD", "Gaming desk decorations", "Gaming decor", 9, 12),
    PhoneStand("phone_stand", "PS", "Wooden phone stands", "Phone stand", 8, 10),
    MiniSign("mini_sign", "MS", "Miniature personalised signs", "Mini sign", 6, 10),
    WallArt("wall_art", "WA", "Layered 3D wall art", "Wall art", 22, 27),
    NameStand("name_stand", "NS", "Personalised name stands", "Name stand", 10, 13),
    Coaster("coaster", "CO", "Personalised wooden coasters", "Coaster", 4, 6, priceSuffix = " each"),
    PhotoFrame("photo_frame", "PF", "Custom wooden photo frames", "Photo frame", 14, 14),
    ModelKit("model_kit", "MK", "Wooden 3D model kits", "Model kit", 10, 25),
    DeskOrganiser("desk_organiser", "DO", "Wooden desk organisers", "Desk organiser", 16, 18),
    ChristmasOrnament("christmas_ornament", "XO", "Personalised Christmas ornaments", "Ornament", 5, 7);

    val priceLabel: String get() = "€$minPrice – €$maxPrice$priceSuffix"

    /** Lowest indicative price, e.g. "From €3" or "From €4 each". */
    val startingPriceLabel: String get() = "From €$minPrice$priceSuffix"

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
