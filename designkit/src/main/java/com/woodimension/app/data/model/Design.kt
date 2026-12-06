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
    ArchBookmark("arch_bookmark", "Arched", 0.3f, setOf(ProductCategory.Bookmark));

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

    companion object {
        /** Categories with a working Creative Studio preview. Others are shown as coming soon. */
        val studioCategories: List<ProductCategory> = listOf(
            ProductCategory.Keychain,
            ProductCategory.Bookmark,
            ProductCategory.Coaster,
        )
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
