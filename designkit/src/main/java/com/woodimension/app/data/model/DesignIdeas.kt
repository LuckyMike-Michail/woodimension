package com.woodimension.app.data.model

import java.time.LocalDate

/** What an idea is for. [months] are when it comes first (1 = January); empty for all year. */
enum class Occasion(val id: String, val label: String, val months: Set<Int> = emptySet()) {
    Christmas("christmas", "Christmas", setOf(11, 12)),
    Teachers("teachers", "Teachers", setOf(5, 6, 12)),
    Gamers("gamers", "Gamers"),
    Family("family", "Family & home"),
    Babies("babies", "Babies"),
    Birthdays("birthdays", "Birthdays"),
    Couples("couples", "Couples", setOf(2));

    companion object {
        fun fromId(id: String?): Occasion? = entries.firstOrNull { it.id == id }
    }
}

/**
 * A ready-made design to start from. Its [design]'s text may hold {name} and {year}, filled in from "Who's it for?"
 * ([nameLabel]; no name asked when it's null). Ideas never carry a photo: [photoHint] says one would suit it.
 */
data class DesignIdea(
    val id: String,
    val title: String,
    val summary: String,
    val occasions: Set<Occasion>,
    val design: Design,
    val nameLabel: String? = "Name",
    /** A name used for the idea's picture in the gallery. */
    val sampleName: String = "Emma",
    val backText: String? = null,
    val photoHint: Boolean = false,
) {
    /** The idea made for [name] (and this [year]), ready to open in Creative Studio. */
    fun personalise(name: String, year: Int = LocalDate.now().year): Design {
        fun fill(t: String) = t.replace("{name}", name.trim()).replace("{year}", year.toString()).trim().take(Design.MAX_TEXT_LENGTH)
        return design.copy(
            name = title.take(Design.MAX_NAME_LENGTH),
            text = fill(design.text),
            backText = fill(design.backText),
        )
    }
}

/**
 * Woodimension's ready-made designs. Built into the app (and the website): to change them, change this list.
 * Text stays within [Design.MAX_TEXT_LENGTH] for names of a normal length; a long name is cut to fit.
 */
object DesignIdeas {
    private fun idea(
        id: String, title: String, summary: String, occasions: Set<Occasion>, category: ProductCategory, shape: DesignShape,
        text: String, nameLabel: String? = "Name", sampleName: String = "Emma", font: EngravingFont = EngravingFont.Rounded,
        pattern: DecorativePattern = DecorativePattern.None, size: TextSize = TextSize.Medium, backText: String? = null,
        photoHint: Boolean = false, keychainSize: KeychainSize = KeychainSize.Medium,
    ) = DesignIdea(
        id, title, summary, occasions,
        Design(
            category = category, shape = shape, text = text, font = font, pattern = pattern, textSize = size, size = keychainSize,
            backCustom = backText != null, backContent = BackContent.Text, backText = backText.orEmpty(),
        ),
        nameLabel, sampleName, backText, photoHint,
    )

    val all: List<DesignIdea> = listOf(
        // Christmas
        idea("first-christmas", "Baby's first Christmas", "A bauble with the baby's name and the year, for the tree every Christmas after.",
            setOf(Occasion.Christmas, Occasion.Babies), ProductCategory.ChristmasOrnament, DesignShape.Bauble, "{name} {year}",
            nameLabel = "Baby's name", sampleName = "Lily", font = EngravingFont.Script, pattern = DecorativePattern.Stars),
        idea("family-tree-ornament", "A tree for each of us", "A little tree ornament for everyone in the family, each with their own name.",
            setOf(Occasion.Christmas, Occasion.Family), ProductCategory.ChristmasOrnament, DesignShape.Tree, "{name}",
            sampleName = "Jack", pattern = DecorativePattern.Dots),
        idea("christmas-star", "Christmas star", "A star with a name and the year. Lovely on a gift as a tag, then on the tree.",
            setOf(Occasion.Christmas), ProductCategory.ChristmasOrnament, DesignShape.Star, "{name} {year}", sampleName = "Noah"),
        idea("merry-christmas-sign", "Merry Christmas sign", "A small hanging sign for the door or the tree.",
            setOf(Occasion.Christmas, Occasion.Family), ProductCategory.MiniSign, DesignShape.HangingSign, "Merry Christmas",
            nameLabel = null, font = EngravingFont.Script, pattern = DecorativePattern.Stars),
        idea("christmas-keychain", "Christmas keychain", "A name on the front and the Christmas it was given on the back.",
            setOf(Occasion.Christmas), ProductCategory.Keychain, DesignShape.Tag, "{name}", pattern = DecorativePattern.Stars,
            backText = "Christmas {year}"),
        // Teachers
        idea("teacher-desk", "Teacher's desk name", "A name stand for the front of the classroom. A thank-you that stays on the desk.",
            setOf(Occasion.Teachers), ProductCategory.NameStand, DesignShape.Plaque, "{name}",
            nameLabel = "Teacher's name", sampleName = "Ms Byrne", font = EngravingFont.Classic),
        idea("thank-you-teacher", "Thank you, teacher", "A heart keychain with their name, and a thank-you on the back.",
            setOf(Occasion.Teachers), ProductCategory.Keychain, DesignShape.Heart, "{name}",
            nameLabel = "Teacher's name", sampleName = "Mr Kelly", backText = "Thank you"),
        idea("reading-bookmark", "For a reader", "A bookmark with their name, for the next good book.",
            setOf(Occasion.Teachers, Occasion.Birthdays), ProductCategory.Bookmark, DesignShape.ArchBookmark, "{name}",
            sampleName = "Aoife", font = EngravingFont.Classic, pattern = DecorativePattern.Leaves),
        // Gamers
        idea("gamertag-controller", "Gamertag controller", "A controller for the desk with a gamertag across the top. It stands in its own base.",
            setOf(Occasion.Gamers, Occasion.Birthdays), ProductCategory.GamingDecor, DesignShape.Controller, "{name}",
            nameLabel = "Gamertag", sampleName = "PlayerOne", font = EngravingFont.Modern),
        idea("pixel-heart", "Pixel heart", "An 8-bit heart with a name, for a gamer you love.",
            setOf(Occasion.Gamers, Occasion.Couples), ProductCategory.GamingDecor, DesignShape.PixelHeart, "{name}",
            nameLabel = "Gamertag or name", sampleName = "Sam", font = EngravingFont.Typewriter),
        idea("gamer-room-sign", "Gamer's room sign", "A standing sign for the desk: whose den it is.",
            setOf(Occasion.Gamers), ProductCategory.MiniSign, DesignShape.StandingSign, "{name}'s den",
            sampleName = "Liam", font = EngravingFont.Typewriter),
        // Family & home
        idea("family-name-stand", "Family name", "The family name on an arched stand for the hall or the mantelpiece.",
            setOf(Occasion.Family), ProductCategory.NameStand, DesignShape.ArchPlaque, "The {name}s",
            nameLabel = "Family name", sampleName = "Murphy", font = EngravingFont.Script, pattern = DecorativePattern.Waves),
        idea("our-home-mountains", "Our home", "Layered mountains with your family's name in the sky.",
            setOf(Occasion.Family), ProductCategory.WallArt, DesignShape.Mountains, "{name} family",
            nameLabel = "Family name", sampleName = "Walsh"),
        idea("established-skyline", "Established", "A layered city skyline with the year your home began.",
            setOf(Occasion.Family, Occasion.Couples), ProductCategory.WallArt, DesignShape.Skyline, "Est. {year}", nameLabel = null),
        idea("family-photo-frame", "Family photo frame", "A frame for your favourite family photo, with the year along the bottom.",
            setOf(Occasion.Family, Occasion.Christmas), ProductCategory.PhotoFrame, DesignShape.FramePortrait, "Family {year}",
            nameLabel = null, pattern = DecorativePattern.Border),
        idea("coaster-set", "Coasters with initials", "A coaster with a name or initials. Make one for each person.",
            setOf(Occasion.Family), ProductCategory.Coaster, DesignShape.Circle, "{name}",
            nameLabel = "Name or initials", sampleName = "A & T", pattern = DecorativePattern.Border),
        idea("desk-organiser", "Desk organiser", "Pens, cards and a phone, tidied away behind a name.",
            setOf(Occasion.Family, Occasion.Teachers), ProductCategory.DeskOrganiser, DesignShape.Organiser, "{name}", sampleName = "Dad"),
        idea("pet-keychain", "Pet keychain", "Your pet's name on the front and their photo on the back.",
            setOf(Occasion.Family), ProductCategory.Keychain, DesignShape.Circle, "{name}",
            nameLabel = "Pet's name", sampleName = "Biscuit", photoHint = true),
        // Babies & birthdays
        idea("nursery-name", "Nursery name", "A soft arched name stand for a baby's room.",
            setOf(Occasion.Babies), ProductCategory.NameStand, DesignShape.ArchPlaque, "{name}",
            nameLabel = "Baby's name", sampleName = "Ella", font = EngravingFont.Script, pattern = DecorativePattern.Stars),
        idea("birthday-keychain", "Birthday keychain", "A name on the front and a birthday wish on the back.",
            setOf(Occasion.Birthdays), ProductCategory.Keychain, DesignShape.Flower, "{name}", sampleName = "Mia",
            backText = "Happy birthday"),
        idea("phone-stand", "Phone stand with a name", "A slot-together phone stand with their name at the top.",
            setOf(Occasion.Birthdays, Occasion.Teachers), ProductCategory.PhoneStand, DesignShape.PhonePanel, "{name}", sampleName = "Conor"),
        // Couples
        idea("couple-frame", "Our photo", "A landscape frame for a couple's photo, with both names along the bottom.",
            setOf(Occasion.Couples), ProductCategory.PhotoFrame, DesignShape.FrameLandscape, "{name}",
            nameLabel = "Both names", sampleName = "Anna & Tom", font = EngravingFont.Script),
    )

    /** Ideas in the order to show them: this month's occasions first, then the rest, as listed. */
    fun ordered(month: Int = LocalDate.now().monthValue): List<DesignIdea> =
        all.sortedBy { idea -> if (idea.occasions.any { month in it.months }) 0 else 1 }

    fun byId(id: String?): DesignIdea? = all.firstOrNull { it.id == id }

    fun forCategory(category: ProductCategory): List<DesignIdea> = ordered().filter { it.design.category == category }
}
