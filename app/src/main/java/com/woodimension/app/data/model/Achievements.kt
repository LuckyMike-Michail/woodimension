package com.woodimension.app.data.model

import java.time.Instant

/**
 * Every achievement, with the key its progress is stored under. Keys never change, so badges
 * unlocked in earlier versions stay unlocked after an update.
 */
enum class AchievementId(val key: String) {
    FirstCreation("first_creation"),
    CreativeMind("creative_mind"),
    WoodExplorer("wood_explorer"),
    Designer("designer"),
    WoodGuardian("wood_guardian"),
    Curator("curator"),
    // Added in 0.2.5.
    ConceptToReality("concept_to_reality"),
    MaterialExplorer("material_explorer"),
    PersonalTouch("personal_touch"),
    CollectionComplete("collection_complete"),
    EarlyExplorer("early_explorer"),
    WoodCareExpert("wood_care_expert");

    companion object {
        fun fromKey(key: String): AchievementId? = entries.firstOrNull { it.key == key }
    }
}

/** What an achievement celebrates. */
enum class AchievementCategory(val label: String) {
    Ownership("Your products"),
    Creativity("Creativity"),
    Learning("Learning"),
    Collecting("Collecting"),
    Community("Community"),
}

/** Organic badge outline; mapped to a polygon in the design system. */
enum class BadgeShape { Cookie, Sunny, Clover, Flower, Burst, Hexagon }

/** Badge colour family; mapped to brand colours in the design system. */
enum class BadgeTone { Terracotta, Forest, Beige, Wood, Spruce, Birch }

data class AchievementDefinition(
    val id: AchievementId,
    val title: String,
    val description: String,
    val hint: String,
    val target: Int,
    val shape: BadgeShape,
    val tone: BadgeTone,
    val category: AchievementCategory,
    /**
     * Only Woodimension can award it (it needs proof the app can't check by itself, such as
     * being on an authorised beta programme). The app never unlocks it on its own.
     */
    val awardedByWoodimension: Boolean = false,
)

data class AchievementState(
    val definition: AchievementDefinition,
    val progress: Int,
    val unlockedAt: Instant?,
) {
    val isUnlocked: Boolean get() = unlockedAt != null
    val fraction: Float get() = if (isUnlocked) 1f else progress.toFloat() / definition.target
}

/**
 * Achievements celebrate owning real pieces, creating, learning and exploring. No purchases,
 * streaks, timers, random rewards or pressure to buy. Each one unlocks once, from something
 * the app can check (or that Woodimension confirms), and repeating an action never unlocks it
 * again.
 */
object Achievements {
    val all: List<AchievementDefinition> = listOf(
        AchievementDefinition(
            AchievementId.FirstCreation, "First Creation", "Register your first product.",
            hint = "Enter the code from a printed certificate.", target = 1,
            shape = BadgeShape.Cookie, tone = BadgeTone.Terracotta, category = AchievementCategory.Ownership,
        ),
        AchievementDefinition(
            AchievementId.CreativeMind, "Creative Mind", "Save your first design.",
            hint = "Save any design in Creative Studio.", target = 1,
            shape = BadgeShape.Sunny, tone = BadgeTone.Beige, category = AchievementCategory.Creativity,
        ),
        AchievementDefinition(
            AchievementId.WoodExplorer, "Wood Explorer", "Explore the Wood Library.",
            hint = "Read about three different woods.", target = 3,
            shape = BadgeShape.Clover, tone = BadgeTone.Forest, category = AchievementCategory.Learning,
        ),
        AchievementDefinition(
            AchievementId.Designer, "Designer", "Complete a customised product design.",
            hint = "Add your text, then choose Finish & share spec.", target = 1,
            shape = BadgeShape.Flower, tone = BadgeTone.Wood, category = AchievementCategory.Creativity,
        ),
        AchievementDefinition(
            AchievementId.WoodGuardian, "Wood Guardian", "Complete a wood care guide.",
            hint = "Tick off every step of any care guide.", target = 1,
            shape = BadgeShape.Hexagon, tone = BadgeTone.Spruce, category = AchievementCategory.Learning,
        ),
        AchievementDefinition(
            AchievementId.Curator, "Curator", "Organise your virtual collection.",
            hint = "Place three products on shelves or mark them as favourites.", target = 3,
            shape = BadgeShape.Burst, tone = BadgeTone.Birch, category = AchievementCategory.Collecting,
        ),
        AchievementDefinition(
            AchievementId.ConceptToReality, "From Concept to Reality", "Complete your first manufacturing order.",
            hint = "Collect a piece made from a design you sent from Creative Studio.", target = 1,
            shape = BadgeShape.Flower, tone = BadgeTone.Terracotta, category = AchievementCategory.Creativity,
        ),
        AchievementDefinition(
            AchievementId.MaterialExplorer, "Material Explorer", "Own pieces made from different woods.",
            hint = "Register products made from two different woods.", target = 2,
            shape = BadgeShape.Clover, tone = BadgeTone.Spruce, category = AchievementCategory.Ownership,
        ),
        AchievementDefinition(
            AchievementId.PersonalTouch, "Personal Touch", "Register a personalised product.",
            hint = "Register a product whose certificate lists its personalisation.", target = 1,
            shape = BadgeShape.Sunny, tone = BadgeTone.Wood, category = AchievementCategory.Ownership,
        ),
        AchievementDefinition(
            AchievementId.CollectionComplete, "Collection Complete", "Complete an official Woodimension collection.",
            hint = "Register one of each product in a collection, shown in My collection.", target = 1,
            shape = BadgeShape.Burst, tone = BadgeTone.Forest, category = AchievementCategory.Collecting,
        ),
        AchievementDefinition(
            AchievementId.EarlyExplorer, "Early Explorer", "Take part in an authorised beta programme.",
            hint = "Awarded by Woodimension to members of an official beta programme, once accounts are available.", target = 1,
            shape = BadgeShape.Cookie, tone = BadgeTone.Birch, category = AchievementCategory.Community,
            awardedByWoodimension = true,
        ),
        AchievementDefinition(
            AchievementId.WoodCareExpert, "Wood Care Expert", "Complete every wood care guide.",
            hint = "Tick off every step of all the care guides in Discover.", target = 1,
            shape = BadgeShape.Hexagon, tone = BadgeTone.Beige, category = AchievementCategory.Learning,
        ),
    )

    fun byId(id: AchievementId): AchievementDefinition = all.first { it.id == id }
}
