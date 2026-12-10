package com.woodimension.app.data.model

import java.time.LocalDate
import java.time.MonthDay

/** The parts of Home you can move, remove and add back (the pen button on Home). */
enum class HomeWidget(val id: String, val label: String, val description: String) {
    Seasonal("seasonal", "Seasonal banner", "Gift ideas for the time of year. It changes with the seasons."),
    Designs("designs", "Your designs", "Your latest designs, and a tile to start a new one."),
    Ideas("ideas", "Ideas", "Ready-made designs to start from, for every occasion."),
    Categories("categories", "Categories", "Jump straight to keychains, coasters, bookmarks or desk decor in the Shop."),
    Featured("featured", "Featured products", "Woodimension's featured products, side by side."),
    HowItWorks("how", "How it works", "Design, we engrave, ready to collect."),
    News("news", "News from the workshop", "Updates from Woodimension, which you can expand or dismiss."),
    Pieces("pieces", "Your pieces", "The pieces you've registered most recently."),
    Badges("badges", "Badges", "The badges you've earned most recently.");

    companion object {
        val defaults: List<HomeWidget> = entries.toList()

        /** The saved layout: widget ids in order. Nothing saved yet means the standard Home. */
        fun parse(stored: String?): List<HomeWidget> {
            if (stored == null) return defaults
            return stored.split(',').mapNotNull { id -> entries.firstOrNull { it.id == id } }.distinct()
        }

        fun encode(layout: List<HomeWidget>): String = layout.joinToString(",") { it.id }
    }
}

/** Where the seasonal banner's button goes. */
sealed interface SeasonAction {
    /** The Shop, showing only [categories] (all products when empty). */
    data class Shop(val categories: Set<ProductCategory> = emptySet()) : SeasonAction
    /** Creative Studio, starting a new design of [category]. */
    data class Design(val category: ProductCategory) : SeasonAction
}

enum class SeasonIcon { Gift, Sparkle, Heart, Flower, Book, Sun, School, Cup }

data class SeasonalBanner(
    val eyebrow: String,
    val title: String,
    val body: String,
    val button: String,
    val action: SeasonAction,
    val icon: SeasonIcon,
    /** Christmas: the banner shows a snowy night with lights, a snowman and a cottage. */
    val festive: Boolean = false,
)

/**
 * The seasonal banner on Home, by date (Irish occasions). Each season runs from its start date until the next one
 * starts. Dates and words are all here, so they're easy to change.
 */
object Seasons {
    private class Season(val from: MonthDay, val banner: SeasonalBanner)

    private val seasons = listOf(
        Season(
            MonthDay.of(1, 1),
            SeasonalBanner(
                "New year", "Start the year with something made for you",
                "A keychain with a name, a date or a word for the year ahead.",
                "Design a keychain", SeasonAction.Design(ProductCategory.Keychain), SeasonIcon.Sparkle,
            ),
        ),
        Season(
            MonthDay.of(2, 1),
            SeasonalBanner(
                "Valentine's Day", "Say it in wood",
                "A heart keychain engraved with a name, initials or a date that matters.",
                "Design one", SeasonAction.Design(ProductCategory.Keychain), SeasonIcon.Heart,
            ),
        ),
        Season(
            MonthDay.of(2, 15),
            SeasonalBanner(
                "Mother's Day", "Something lasting for Mam",
                "Mother's Day is in March. Order early and her name, engraved in birch, is ready in time.",
                "Shop gifts", SeasonAction.Shop(), SeasonIcon.Flower,
            ),
        ),
        Season(
            MonthDay.of(4, 1),
            SeasonalBanner(
                "Spring", "Fresh pages, fresh bookmarks",
                "An engraved bookmark for whoever's reading this spring.",
                "Design a bookmark", SeasonAction.Design(ProductCategory.Bookmark), SeasonIcon.Book,
            ),
        ),
        Season(
            MonthDay.of(6, 1),
            SeasonalBanner(
                "Father's Day", "Made for Dad",
                "Father's Day is the third Sunday in June. A keychain or a desk piece he'll use every day.",
                "Shop gifts", SeasonAction.Shop(), SeasonIcon.Gift,
            ),
        ),
        Season(
            MonthDay.of(6, 22),
            SeasonalBanner(
                "Summer", "Coasters for long summer evenings",
                "Engraved coasters for the garden table, or to give away.",
                "Design a coaster", SeasonAction.Design(ProductCategory.Coaster), SeasonIcon.Sun,
            ),
        ),
        Season(
            MonthDay.of(8, 21),
            SeasonalBanner(
                "Back to school", "Ready for the new school year",
                "A name keychain for the school bag, or a bookmark for the first book of the year.",
                "Design a keychain", SeasonAction.Design(ProductCategory.Keychain), SeasonIcon.School,
            ),
        ),
        Season(
            MonthDay.of(10, 1),
            SeasonalBanner(
                "Autumn", "Cosy evenings, warm drinks",
                "Coasters with your own design, for tea-and-blanket season.",
                "Design a coaster", SeasonAction.Design(ProductCategory.Coaster), SeasonIcon.Cup,
            ),
        ),
        Season(
            MonthDay.of(11, 1),
            SeasonalBanner(
                "Christmas gifts", "Engraved gifts they'll keep for years",
                "Order early so your gift is ready before Christmas.",
                "Shop gifts", SeasonAction.Shop(), SeasonIcon.Gift, festive = true,
            ),
        ),
        Season(
            MonthDay.of(12, 25),
            SeasonalBanner(
                "Happy Christmas", "Got a gift card or some Christmas money?",
                "Design something for yourself: a keychain, a bookmark or a set of coasters.",
                "Open Creative Studio", SeasonAction.Design(ProductCategory.Keychain), SeasonIcon.Sparkle, festive = true,
            ),
        ),
    )

    fun forDate(date: LocalDate): SeasonalBanner {
        val day = MonthDay.from(date)
        return seasons.last { !day.isBefore(it.from) }.banner
    }
}
