package com.woodimension.app.data.content

import com.woodimension.app.data.model.CareGuide
import com.woodimension.app.data.model.ProductCategory
import com.woodimension.app.data.model.WoodAvailability
import com.woodimension.app.data.model.WoodLibraryEntry
import com.woodimension.app.data.model.WoodType

object WoodLibrary {
    val entries: List<WoodLibraryEntry> = listOf(
        WoodLibraryEntry(
            id = "birch", name = "Birch", botanicalName = "Betula",
            availability = WoodAvailability.Available,
            appearance = "Pale cream to light honey, with a subtle, even grain. Engraving shows up as a warm, rich brown.",
            texture = "Fine and smooth. Birch plywood is made from thin layers, which keeps it flat and stable.",
            durability = "Moderately hard and resistant to warping. Ideal for indoor items that are handled every day.",
            care = "Dust with a dry cloth. Wipe spills quickly and let the piece dry naturally away from heat.",
            funFact = "Birch is often one of the first trees to grow back after a forest is cleared.",
            baseColor = 0xFFEBD3AE, grainColor = 0xFFC9A57A,
        ),
        WoodLibraryEntry(
            id = "spruce", name = "Spruce", botanicalName = "Picea",
            availability = WoodAvailability.ComingSoon,
            appearance = "Creamy white to pale yellow with soft, straight lines from its growth rings.",
            texture = "Straight-grained with a light, slightly silky feel. Lighter in weight than birch.",
            durability = "A softwood, so it dents more easily. Best for decorative pieces rather than heavy wear.",
            care = "Handle gently, keep dry and avoid pressing hard objects into the surface.",
            funFact = "Spruce is prized for the soundboards of guitars and violins because it carries vibration so well.",
            baseColor = 0xFFF0DCA8, grainColor = 0xFFCFAE6E,
        ),
        WoodLibraryEntry(
            id = "oak", name = "Oak", botanicalName = "Quercus",
            availability = WoodAvailability.LibraryOnly,
            appearance = "Light to mid brown with a bold, open grain and distinctive ray flecks.",
            texture = "Coarse and open-pored. You can often feel the grain.",
            durability = "Hard, heavy and very durable. A classic for furniture and flooring.",
            care = "Dust regularly and re-oil occasionally if the finish looks dry.",
            funFact = "Some oak trees live for more than a thousand years.",
            baseColor = 0xFFC9A06A, grainColor = 0xFF9C7140,
        ),
        WoodLibraryEntry(
            id = "walnut", name = "Walnut", botanicalName = "Juglans",
            availability = WoodAvailability.LibraryOnly,
            appearance = "Rich chocolate brown, sometimes with purple or golden streaks.",
            texture = "Medium texture with a fine, satiny lustre when finished.",
            durability = "Strong and stable. Popular for fine furniture and musical instruments.",
            care = "Keep out of strong sunlight, which can lighten walnut over time.",
            funFact = "Walnut tends to get lighter with age, while many other woods get darker.",
            baseColor = 0xFF7A5238, grainColor = 0xFF4E3121,
        ),
        WoodLibraryEntry(
            id = "beech", name = "Beech", botanicalName = "Fagus",
            availability = WoodAvailability.LibraryOnly,
            appearance = "Pale pinkish brown with small darker flecks.",
            texture = "Fine, tight and even. Very smooth after sanding.",
            durability = "Hard and strong, but moves with changes in humidity.",
            care = "Keep humidity steady and avoid leaving it wet.",
            funFact = "Beech is often used for kitchen utensils and toys because it's smooth and doesn't splinter easily.",
            baseColor = 0xFFE2BE98, grainColor = 0xFFB88D66,
        ),
        WoodLibraryEntry(
            id = "cherry", name = "Cherry", botanicalName = "Prunus",
            availability = WoodAvailability.LibraryOnly,
            appearance = "Pinkish when freshly cut, deepening to reddish brown with light exposure.",
            texture = "Fine, smooth and straight-grained.",
            durability = "Moderately hard and stable once dried.",
            care = "Let it age evenly. Avoid leaving objects on top in strong sunlight, as they leave pale marks.",
            funFact = "Cherry darkens noticeably within its first few months in daylight.",
            baseColor = 0xFFC98A63, grainColor = 0xFF96593A,
        ),
    )

    fun entry(id: String): WoodLibraryEntry? = entries.firstOrNull { it.id == id }
}

object CareContent {
    val guides: List<CareGuide> = listOf(
        CareGuide(
            id = "everyday", title = "Everyday care", minutes = 5,
            summary = "Simple habits that keep any wooden piece looking good.",
            steps = listOf(
                "Dust with a soft, dry cloth.",
                "Wipe spills straight away with a barely damp cloth, then dry.",
                "Keep it away from radiators, stoves and direct sunlight.",
                "Never soak wood or put it in the dishwasher.",
                "Store it somewhere dry with steady temperature.",
            ),
        ),
        CareGuide(
            id = "engraving", title = "Caring for engraved details", minutes = 5,
            summary = "Keep engraving crisp and clean.",
            steps = listOf(
                "Use a soft, dry brush to lift dust from engraved lines.",
                "Avoid scrubbing, which can wear down the edges of letters.",
                "Don't use household sprays or harsh cleaners.",
                "If the surface feels dry, use a small amount of furniture wax and buff gently. Check the wax label first.",
            ),
        ),
        CareGuide(
            id = "coasters", title = "Refreshing coasters", minutes = 20,
            summary = "Bring tired coasters back to life.",
            steps = listOf(
                "Wipe the coasters and let them dry completely for a day.",
                "If the surface feels rough, sand very lightly along the grain with fine sandpaper.",
                "Remove dust with a dry cloth.",
                "Apply a thin coat of a wood wax or oil suitable for the job, following its label.",
                "Buff off the excess and let it cure as the label recommends.",
            ),
        ),
        CareGuide(
            id = "ornaments", title = "Storing ornaments", minutes = 10,
            summary = "Pack decorations so they're perfect next year.",
            steps = listOf(
                "Dust ornaments before packing.",
                "Wrap each one in tissue paper.",
                "Store in a box in a dry room, not a damp attic or shed.",
                "Keep heavy items off the top of the box.",
            ),
        ),
    )

    fun guide(id: String): CareGuide? = guides.firstOrNull { it.id == id }

    fun instructionsFor(category: ProductCategory, wood: WoodType): List<String> {
        val base = listOf(
            "Dust with a soft, dry cloth.",
            "Keep away from water, radiators and direct sunlight.",
            "Do not soak or put in the dishwasher.",
        )
        val specific = when (category) {
            ProductCategory.Keychain -> "Dry it promptly if it gets wet in a pocket or bag."
            ProductCategory.Coaster -> "Wipe dry after use. Avoid very hot pans."
            ProductCategory.WallArt -> "Dust the layers with a soft brush. Hang away from humid rooms."
            ProductCategory.ModelKit -> "Handle joints gently. Store away from heavy objects."
            ProductCategory.ChristmasOrnament -> "Wrap in tissue paper when storing after the season."
            ProductCategory.PhoneStand -> "Remove dust from the slot before inserting your phone."
            else -> "Clean engraved areas with a soft, dry brush."
        }
        val woodNote = if (wood == WoodType.Spruce) "Spruce is soft: avoid pressing sharp objects into it." else null
        return base + specific + listOfNotNull(woodNote)
    }
}
