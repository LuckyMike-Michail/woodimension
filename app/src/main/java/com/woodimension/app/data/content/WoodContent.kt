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
            id = "cleaning", title = "General cleaning", minutes = 5,
            summary = "Keep any birch piece clean without harming it.",
            steps = listOf(
                "Brush dust out of the engraving with a soft, dry brush, such as a clean toothbrush or make-up brush.",
                "Wipe the surface with a soft, dry cloth.",
                "For marks, use a cloth that is only slightly damp, with a drop of mild washing-up liquid if needed.",
                "Dry the piece straight away with a clean towel, and let it air-dry standing on its edge.",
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
            id = "keychains", title = "Caring for keychains", minutes = 5,
            summary = "Handled every day, so expect gentle wear: the edges soften and the wood darkens a little. That patina is part of the look.",
            steps = KEYCHAIN_CARE,
        ),
        CareGuide(
            id = "bookmarks", title = "Caring for bookmarks", minutes = 5,
            summary = "Thin and long, so the main risks are snapping and marking your book's pages.",
            steps = BOOKMARK_CARE,
        ),
        CareGuide(
            id = "coasters-care", title = "Caring for coasters", minutes = 5,
            summary = "Coasters meet the most water, from spills and dripping glasses, so they need the most care.",
            steps = COASTER_CARE,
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

    /** The quick care card (Woodimension's Birch Wood Care Guide), then what matters most for this product. */
    fun instructionsFor(category: ProductCategory, wood: WoodType): List<String> {
        val base = listOf(
            "Wipe with a soft, dry or barely damp cloth, and dry it straight away if it gets wet.",
            "Brush dust out of the engraving with a soft, dry brush.",
            "Keep it out of strong, direct sun and away from heat: no windowsills or hot car dashboards.",
            "Never soak it, rinse it under the tap or put it in the dishwasher.",
            "Don't use bleach, alcohol, sprays or harsh cleaners.",
        )
        val specific = when (category) {
            ProductCategory.Keychain -> KEYCHAIN_CARE
            ProductCategory.Bookmark -> BOOKMARK_CARE
            ProductCategory.Coaster -> COASTER_CARE
            ProductCategory.WallArt -> listOf("Dust the layers with a soft brush. Hang away from humid rooms.")
            ProductCategory.ModelKit -> listOf("Handle joints gently. Store away from heavy objects.")
            ProductCategory.ChristmasOrnament -> listOf("Wrap in tissue paper when storing after the season.")
            ProductCategory.PhoneStand -> listOf("Remove dust from the slot before inserting your phone.")
            else -> emptyList()
        }
        val woodNote = if (wood == WoodType.Spruce) "Spruce is soft: avoid pressing sharp objects into it." else null
        return base + specific + listOfNotNull(woodNote)
    }
}

// Woodimension's Birch Wood Care Guide (7 Dec 2026), per product.

private val KEYCHAIN_CARE = listOf(
    "Keep it dry. If it gets wet in the rain or a wet pocket, pat it dry and let it air-dry before putting it back with your keys.",
    "Take it off before swimming, and never put it through the washing machine in a pocket.",
    "Keys and coins rub against the face: clip it on the outside of a bag, or keep it in a separate pocket from sharp keys.",
    "Use a split ring or clasp that fits loosely. A tight or heavy ring strains the thin wood around the hole.",
    "Don't leave it in a hot car or on a sunny dashboard for long.",
    "Every few months, rub in a tiny amount of beeswax or wood balm to help it resist dirt and moisture.",
)

private val BOOKMARK_CARE = listOf(
    "Don't bend it. Wooden bookmarks are rigid: bending it, or sitting on a book with it inside, can crack it.",
    "Before first use, wipe it with a dry cloth to remove dust from the engraving, so nothing rubs onto the paper.",
    "Store books flat or upright on a shelf, not stuffed into a full bag where the bookmark can be pressed or twisted.",
    "Keep it away from damp: not in a book in a damp room, a steamy bathroom or a bag that's been in the rain.",
    "Avoid windowsills: long hours in direct sun fade the engraving and yellow the birch.",
    "Clean it with a soft brush and a dry cloth only. Bookmarks rarely need anything more.",
)

private val COASTER_CARE = listOf(
    "Dry it after use: wipe off any drips, then stand it on its edge so air reaches both sides.",
    "Don't leave a wet glass on it for hours: constant moisture leads to rings, stains and warping.",
    "Hot drinks are fine; hot pans are not. Don't use it as a trivet for pots, pans or dishes straight from the oven.",
    "Never soak it or put it in the dishwasher: hot water and detergent swell the layers and can split the plywood.",
    "Store coasters flat, in a stack or holder, in a dry place.",
    "If one warps slightly, let it dry fully, then leave it flat under a few heavy books for a day or two.",
    "Clean it with a barely damp cloth and dry it straight away. For sticky spills, add a drop of mild washing-up liquid.",
)
