package com.woodimension.app.data.content

import com.woodimension.app.data.model.WoodType

/**
 * Care guides and reminder intervals for each wood the app offers, in one place.
 *
 * TODO(owner): everything below is PLACEHOLDER text and PLACEHOLDER intervals. Replace them with
 * Woodimension's real advice before release. Nothing here is woodworking guidance; it only
 * reuses the general care already in the app (dust, keep dry, avoid heat).
 */
object WoodCare {

    /** What a wood's guide shows, and how often a reminder comes. */
    data class WoodGuide(
        val wood: WoodType,
        val title: String,
        val intro: String,
        /** Regular care steps. */
        val steps: List<String>,
        /** TODO(owner): placeholder. How many days between care reminders for this wood. */
        val reminderIntervalDays: Int,
        /** The task named in the reminder, e.g. "Time to oil your birch tray". */
        val reminderTask: String,
    )

    val guides: List<WoodGuide> = listOf(
        WoodGuide(
            wood = WoodType.Birch,
            title = "Caring for birch",
            intro = "TODO(owner): placeholder. A few simple habits for birch pieces.",
            steps = listOf(
                "Dust with a soft, dry cloth.",
                "Wipe spills straight away, then dry.",
                "Keep it away from radiators, stoves and direct sunlight.",
                "TODO(owner): add birch-specific advice (oiling, waxing and how often).",
            ),
            reminderIntervalDays = 90,
            reminderTask = "Time to give your birch a little care",
        ),
        WoodGuide(
            wood = WoodType.Spruce,
            title = "Caring for spruce",
            intro = "TODO(owner): placeholder. Spruce isn't available yet; this will be confirmed before it is.",
            steps = listOf(
                "Dust with a soft, dry cloth.",
                "Spruce is soft: avoid pressing sharp objects into it.",
                "Keep it dry and away from heat.",
                "TODO(owner): add spruce-specific advice.",
            ),
            reminderIntervalDays = 90,
            reminderTask = "Time to give your spruce a little care",
        ),
    )

    fun forWood(wood: WoodType): WoodGuide = guides.first { it.wood == wood }

    fun forWoodId(id: String): WoodGuide? = guides.firstOrNull { it.wood.id == id }

    /**
     * TODO(owner): placeholder. How many pieces' care a person marks as done, after a
     * reminder, to earn Wood Care Expert without reading every guide in Discover.
     */
    const val CARE_DONE_FOR_EXPERT = 3
}
