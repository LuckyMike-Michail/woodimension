package com.woodimension.app.data.model

import java.time.Instant

/** Outlines available in Creative Studio. [aspect] is width / height. */
enum class DesignShape(
    val id: String,
    val displayName: String,
    val aspect: Float,
    val categories: Set<ProductCategory>,
) {
    Tag("tag", "Rounded tag", 1.55f, setOf(ProductCategory.Keychain)),
    Circle("circle", "Circle", 1f, setOf(ProductCategory.Keychain, ProductCategory.Coaster)),
    Hexagon("hexagon", "Hexagon", 1.1f, setOf(ProductCategory.Keychain, ProductCategory.Coaster)),
    Shield("shield", "Shield", 0.86f, setOf(ProductCategory.Keychain)),
    Heart("heart", "Heart", 1.08f, setOf(ProductCategory.Keychain)),
    Flower("flower", "Flower", 1f, setOf(ProductCategory.Keychain, ProductCategory.Coaster)),
    Square("square", "Soft square", 1f, setOf(ProductCategory.Coaster)),
    Bookmark("bookmark", "Classic", 0.3f, setOf(ProductCategory.Bookmark)),
    ArchBookmark("arch_bookmark", "Arched", 0.3f, setOf(ProductCategory.Bookmark)),
    Controller("controller", "Controller", 1.6f, setOf(ProductCategory.GamingDecor)),
    PixelHeart("pixel_heart", "Pixel heart", 9f / 7f, setOf(ProductCategory.GamingDecor)),
    Mountains("mountains", "Mountains", 1.4f, setOf(ProductCategory.WallArt)),
    Skyline("skyline", "City skyline", 1.4f, setOf(ProductCategory.WallArt)),
    Plaque("plaque", "Classic", 2.8f, setOf(ProductCategory.NameStand)),
    ArchPlaque("arch_plaque", "Arched top", 2.6f, setOf(ProductCategory.NameStand)),
    Bauble("bauble", "Bauble", 0.85f, setOf(ProductCategory.ChristmasOrnament)),
    Star("star", "Star", 1f, setOf(ProductCategory.ChristmasOrnament)),
    Tree("tree", "Tree", 0.8f, setOf(ProductCategory.ChristmasOrnament)),
    PhonePanel("phone_panel", "Classic", 90f / 130f, setOf(ProductCategory.PhoneStand)),
    HangingSign("hanging_sign", "Hanging", 2f, setOf(ProductCategory.MiniSign)),
    StandingSign("standing_sign", "Standing", 2f, setOf(ProductCategory.MiniSign)),
    FrameLandscape("frame_landscape", "Landscape", 200f / 154f, setOf(ProductCategory.PhotoFrame)),
    FramePortrait("frame_portrait", "Portrait", 154f / 200f, setOf(ProductCategory.PhotoFrame)),
    Organiser("organiser", "Classic", 2f, setOf(ProductCategory.DeskOrganiser));

    companion object {
        fun fromId(id: String): DesignShape = entries.firstOrNull { it.id == id } ?: Tag
        fun forCategory(category: ProductCategory): List<DesignShape> = entries.filter { category in it.categories }
        fun defaultFor(category: ProductCategory): DesignShape = forCategory(category).firstOrNull() ?: Tag
    }
}

enum class EngravingFont(val id: String, val displayName: String) {
    Rounded("rounded", "Rounded"),
    Classic("classic", "Classic serif"),
    Modern("modern", "Modern sans"),
    Typewriter("typewriter", "Typewriter"),
    Script("script", "Script");

    companion object {
        fun fromId(id: String): EngravingFont = entries.firstOrNull { it.id == id } ?: Rounded
    }
}

enum class DecorativePattern(val id: String, val displayName: String) {
    None("none", "None"),
    Border("border", "Border"),
    Stars("stars", "Stars"),
    Leaves("leaves", "Leaves"),
    Waves("waves", "Waves"),
    Dots("dots", "Dots");

    companion object {
        fun fromId(id: String): DecorativePattern = entries.firstOrNull { it.id == id } ?: None
    }
}

enum class EngravingDepth(val id: String, val displayName: String, val alpha: Float, val glow: Float) {
    Light("light", "Light", 0.55f, 0f),
    Medium("medium", "Medium", 0.78f, 2f),
    Deep("deep", "Deep", 0.95f, 5f);

    companion object {
        fun fromId(id: String): EngravingDepth = entries.firstOrNull { it.id == id } ?: Medium
    }
}

/** How much of the piece a photo covers: [fraction] of the space the text may use. */
enum class PhotoSize(val id: String, val label: String, val fraction: Float) {
    Small("s", "S", 0.5f),
    Medium("m", "M", 0.75f),
    Large("l", "L", 1f);

    companion object {
        fun fromId(id: String?): PhotoSize = entries.firstOrNull { it.id == id } ?: Medium
    }
}

/**
 * How the customer cropped their photo into its space on the piece: the photo point ([x], [y], fractions of its width
 * and height) that sits in the middle of the space, and [zoom], where 1 just fills the space and less than 1 shows
 * more of the photo (down to the whole photo with plain wood around it).
 */
data class PhotoCrop(val x: Float = 0.5f, val y: Float = 0.5f, val zoom: Float = 1f) {
    /** Stored as "x,y,zoom". */
    val id: String get() = String.format(java.util.Locale.ROOT, "%.4f,%.4f,%.4f", x, y, zoom)

    /**
     * Where the whole photo ([photoW] × [photoH]) is drawn so this crop fills the space [left], [top], [width],
     * [height]: left, top, width and height of the photo. Clip to the space when drawing.
     */
    fun place(photoW: Float, photoH: Float, left: Float, top: Float, width: Float, height: Float): FloatArray {
        val scale = maxOf(width / photoW, height / photoH) * zoom
        val w = photoW * scale
        val h = photoH * scale
        return floatArrayOf(left + width / 2f - x * w, top + height / 2f - y * h, w, h)
    }

    companion object {
        const val MIN_ZOOM = 0.05f
        const val MAX_ZOOM = 4f
        val Centre = PhotoCrop()

        fun fromId(id: String?): PhotoCrop {
            val parts = id?.split(',')?.mapNotNull { it.trim().toFloatOrNull() } ?: return Centre
            if (parts.size != 3) return Centre
            return PhotoCrop(parts[0].coerceIn(0f, 1f), parts[1].coerceIn(0f, 1f), parts[2].coerceIn(MIN_ZOOM, MAX_ZOOM))
        }

        /** The zoom that shows the whole photo inside the space (no part cut off). */
        fun fitZoom(photoW: Float, photoH: Float, spaceAspect: Float): Float {
            val photoAspect = photoW / photoH
            val fit = minOf(spaceAspect / photoAspect, photoAspect / spaceAspect)
            return fit.coerceIn(MIN_ZOOM, 1f)
        }
    }
}

/** Whether this product can have a photo engraved on it (a photo frame holds a real print instead). */
val ProductCategory.takesPhoto: Boolean get() = this != ProductCategory.PhotoFrame

enum class TextSize(val id: String, val label: String, val scale: Float) {
    Small("s", "S", 0.72f),
    Medium("m", "M", 1f),
    Large("l", "L", 1.3f),
    ExtraLarge("xl", "XL", 1.6f);

    companion object {
        fun fromId(id: String): TextSize = entries.firstOrNull { it.id == id } ?: Medium
    }
}

/** A Creative Studio design. Offsets are fractions of the product width/height from centre. */
data class Design(
    val id: Long = 0,
    val name: String = "My keychain",
    val category: ProductCategory = ProductCategory.Keychain,
    val wood: WoodType = WoodType.Birch,
    val shape: DesignShape = DesignShape.Tag,
    val text: String = "",
    val font: EngravingFont = EngravingFont.Rounded,
    val pattern: DecorativePattern = DecorativePattern.None,
    val depth: EngravingDepth = EngravingDepth.Medium,
    val textSize: TextSize = TextSize.Medium,
    val textOffsetX: Float = 0f,
    val textOffsetY: Float = 0f,
    /** Keychains only: Small, Medium or Large (see [KeychainSizes]). */
    val size: KeychainSize = KeychainSize.Default,
    /**
     * Keychains: a personalised back (+€2): the logo on [backLogoSide], a short divider, and opposite it [backText]
     * or [backPicture]. Without it the back has just the small logo badge in its top-right corner.
     */
    val backCustom: Boolean = false,
    val backLogoSide: LogoSide = LogoSide.Left,
    val backContent: BackContent = BackContent.Text,
    val backText: String = "",
    val backFont: EngravingFont = EngravingFont.Rounded,
    val backTextSize: TextSize = TextSize.Medium,
    val backPicture: String = "heart",
    /**
     * The customer's own photo, engraved on the front: the name of a file in the app's private storage on their
     * phone (DesignPhotos). It is never uploaded: a request only says there is a photo, and the customer sends the
     * photo to Woodimension themselves. Empty for none. In Studio (a design read from a request) it is
     * [PHOTO_SENT_SEPARATELY].
     */
    val photo: String = "",
    val photoSize: PhotoSize = PhotoSize.Medium,
    /** How [photo] is cropped into its space. */
    val photoCrop: PhotoCrop = PhotoCrop.Centre,
    /** The customer's own photo on a personalised keychain back ([BackContent.Photo]); kept like [photo]. */
    val backPhoto: String = "",
    val backPhotoCrop: PhotoCrop = PhotoCrop.Centre,
    val isComplete: Boolean = false,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now(),
    /**
     * Local design reference, e.g. "WDD-7F3K-92QD". Given when the design is first saved and
     * kept for its lifetime (a duplicate gets its own). It identifies the design on this device
     * only: it is not an order number and nothing has been sent to Woodimension.
     */
    val reference: String = "",
) {
    val isSaved: Boolean get() = id > 0

    /** A photo is engraved on the front (photo frames hold a real print instead, so they never take one). */
    val hasPhoto: Boolean get() = photo.isNotEmpty() && category.takesPhoto
    /** A photo is engraved on the keychain's personalised back. */
    val hasBackPhoto: Boolean get() = category == ProductCategory.Keychain && backCustom && backContent == BackContent.Photo && backPhoto.isNotEmpty()

    companion object {
        /** Categories with a working Creative Studio preview. Others are shown as coming soon. */
        val studioCategories: List<ProductCategory> = listOf(
            ProductCategory.Keychain,
            ProductCategory.Bookmark,
            ProductCategory.Coaster,
            ProductCategory.NameStand,
            ProductCategory.GamingDecor,
            ProductCategory.WallArt,
            ProductCategory.ChristmasOrnament,
            ProductCategory.PhoneStand,
            ProductCategory.MiniSign,
            ProductCategory.PhotoFrame,
            ProductCategory.DeskOrganiser,
            // Not yet: ProductCategory.ModelKit (many slot-together pieces; needs its own design work).
        )
        /** Stands in for a photo in a design read from a request: the customer sends the photo itself separately. */
        const val PHOTO_SENT_SEPARATELY = "sent-by-customer"
        const val MAX_TEXT_LENGTH = 18
        const val MAX_OFFSET = 0.38f
        const val MAX_NAME_LENGTH = 40
    }
}

/** Generates and checks local design references ("WDD-" + two groups of four). */
object DesignReference {
    const val PREFIX = "WDD-"

    /** No 0/O or 1/I, so a reference read aloud or copied by hand can't be mistaken. */
    private const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private val pattern = Regex("^WDD-[A-HJ-NP-Z2-9]{4}-[A-HJ-NP-Z2-9]{4}$")

    fun generate(random: kotlin.random.Random = kotlin.random.Random.Default): String {
        val chars = (1..8).map { ALPHABET[random.nextInt(ALPHABET.length)] }.joinToString("")
        return PREFIX + chars.take(4) + "-" + chars.drop(4)
    }

    fun isValid(reference: String): Boolean = pattern.matches(reference)
}
