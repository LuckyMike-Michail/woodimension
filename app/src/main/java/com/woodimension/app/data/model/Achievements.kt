package com.woodimension.app.data.model

import java.time.Instant

enum class AchievementId(val key: String) {
    FirstCreation("first_creation"),
    CreativeMind("creative_mind"),
    WoodExplorer("wood_explorer"),
    Designer("designer"),
    WoodGuardian("wood_guardian"),
    Curator("curator");

    companion object {
        fun fromKey(key: String): AchievementId? = entries.firstOrNull { it.key == key }
    }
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
 * Achievements reward creativity, learning and exploration only.
 * No purchases, streaks, timers or random rewards.
 */
object Achievements {
    val all: List<AchievementDefinition> = listOf(
        AchievementDefinition(
            AchievementId.FirstCreation, "First Creation", "Register your first product.",
            hint = "Enter the code from a printed certificate.", target = 1,
            shape = BadgeShape.Cookie, tone = BadgeTone.Terracotta,
        ),
        AchievementDefinition(
            AchievementId.CreativeMind, "Creative Mind", "Save your first design.",
            hint = "Save any design in Creative Studio.", target = 1,
            shape = BadgeShape.Sunny, tone = BadgeTone.Beige,
        ),
        AchievementDefinition(
            AchievementId.WoodExplorer, "Wood Explorer", "Explore the Wood Library.",
            hint = "Read about three different woods.", target = 3,
            shape = BadgeShape.Clover, tone = BadgeTone.Forest,
        ),
        AchievementDefinition(
            AchievementId.Designer, "Designer", "Complete a customised product design.",
            hint = "Add your text, then choose Finish & export.", target = 1,
            shape = BadgeShape.Flower, tone = BadgeTone.Wood,
        ),
        AchievementDefinition(
            AchievementId.WoodGuardian, "Wood Guardian", "Complete a wood care guide.",
            hint = "Tick off every step of any care guide.", target = 1,
            shape = BadgeShape.Hexagon, tone = BadgeTone.Spruce,
        ),
        AchievementDefinition(
            AchievementId.Curator, "Curator", "Organise your virtual collection.",
            hint = "Place three products on shelves or mark them as favourites.", target = 3,
            shape = BadgeShape.Burst, tone = BadgeTone.Birch,
        ),
    )

    fun byId(id: AchievementId): AchievementDefinition = all.first { it.id == id }
}
