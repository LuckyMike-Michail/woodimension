package com.woodimension.app.data.content

import com.woodimension.app.data.model.ProductCategory
import com.woodimension.app.data.model.WoodType

/**
 * Care guides and reminder intervals for each wood the app offers, in one place. Birch is Woodimension's own Birch
 * Wood Care Guide (7 Dec 2026). Spruce isn't offered yet: its text is a placeholder until it is.
 */
object WoodCare {

    /** What a wood's guide shows, and how often a reminder comes. */
    data class WoodGuide(
        val wood: WoodType,
        val title: String,
        val intro: String,
        /** Regular care steps. */
        val steps: List<String>,
        /** How many days between care reminders for this wood. */
        val reminderIntervalDays: Int,
        /** The task named in the reminder, e.g. "Time to oil your birch tray". */
        val reminderTask: String,
    )

    val guides: List<WoodGuide> = listOf(
        WoodGuide(
            wood = WoodType.Birch,
            title = "Caring for birch",
            intro = "Keep birch pieces dry, out of strong sun and away from heat, and wipe them with a dry or barely damp " +
                "cloth. These few habits prevent almost all damage. Each piece is cut from 3 mm birch plywood (thin layers " +
                "of birch glued together) and the design is laser-engraved, burned into the wood, so it won't peel or rub " +
                "off like a print. The edges and grooves can pick up dirt over time.",
            steps = listOf(
                "Brush dust out of the engraving with a soft, dry brush, such as a clean toothbrush or make-up brush.",
                "Wipe the surface with a soft, dry cloth.",
                "For marks, use a cloth that is only slightly damp, with a drop of mild washing-up liquid if needed.",
                "Dry the piece straight away with a clean towel, and let it air-dry standing on its edge.",
                "Never soak a piece, put it in the dishwasher or run it under the tap.",
                "Keep it away from bleach, alcohol, sprays and harsh cleaners: they can stain the wood.",
                "Some natural variation in colour and grain is normal: no two birch pieces look exactly alike.",
            ),
            // The guide's "every few months" (a little beeswax or wood balm on keychains, a fresh coat on coasters).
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

    /**
     * How often a piece's care reminder comes and what it asks for. Pieces used every day (keychains, coasters) are
     * reminded monthly, and every [deepEvery]th reminder is the deeper care from the guide (wax, a fresh coat of
     * finish), which comes to about every three months. Bookmarks rarely need more than a dust. Other products follow
     * their wood's guide.
     */
    data class CarePlan(
        val intervalDays: Int,
        val task: String,
        /** The deeper care, every [deepEvery]th reminder; null when there isn't any. */
        val deepTask: String? = null,
        val deepEvery: Int = 3,
        /** For the passport: what the reminders are, in a few words. */
        val summary: String,
    ) {
        /** The task for the next reminder, after care has been marked done [doneCount] times. */
        fun nextTask(doneCount: Int): String =
            if (deepTask != null && (doneCount + 1) % deepEvery == 0) deepTask else task
    }

    fun planFor(category: ProductCategory, wood: WoodType): CarePlan = when (category) {
        ProductCategory.Keychain -> CarePlan(
            intervalDays = 30,
            task = "Time to clean your keychain",
            deepTask = "Time to clean and wax your keychain",
            summary = "Every month, with a little beeswax or wood balm every third time.",
        )
        ProductCategory.Coaster -> CarePlan(
            intervalDays = 30,
            task = "Time to check your coaster",
            deepTask = "Time to refresh your coaster's finish",
            summary = "Every month, with a fresh coat of finish every third time.",
        )
        ProductCategory.Bookmark -> CarePlan(
            intervalDays = 90,
            task = "Time to dust your bookmark",
            summary = "Every three months: a soft brush and a dry cloth.",
        )
        else -> forWood(wood).let { CarePlan(it.reminderIntervalDays, it.reminderTask, summary = "About every ${it.reminderIntervalDays} days.") }
    }

    fun forWood(wood: WoodType): WoodGuide = guides.first { it.wood == wood }

    fun forWoodId(id: String): WoodGuide? = guides.firstOrNull { it.wood.id == id }

    /**
     * TODO(owner): placeholder. How many pieces' care a person marks as done, after a
     * reminder, to earn Wood Care Expert without reading every guide in Discover.
     */
    const val CARE_DONE_FOR_EXPERT = 3
}
