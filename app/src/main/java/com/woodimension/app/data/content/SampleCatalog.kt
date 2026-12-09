package com.woodimension.app.data.content

import com.woodimension.app.data.model.Announcement
import com.woodimension.app.data.model.CatalogProduct
import com.woodimension.app.data.model.LabsProject
import com.woodimension.app.data.model.LabsStatus
import com.woodimension.app.data.model.ProductAvailability
import com.woodimension.app.data.model.ProductCategory

/**
 * Bundled catalogue content. Replace with a remote catalogue later by providing a new
 * CatalogRepository implementation; screens only depend on the repository interface.
 *
 * Adding real product facts: put a photo in res/drawable and set
 * `image = ProductImageSource.Resource(R.drawable.…)`, and set `dimensions` once the size is
 * confirmed. Leave them unset rather than guessing: the app then shows labelled placeholder
 * artwork and "Not published yet".
 */
object SampleCatalog {

    val products: List<CatalogProduct> = listOf(
        CatalogProduct(
            id = "personalised-keychain",
            category = ProductCategory.Keychain,
            name = "Personalised Keychain",
            tagline = "A little piece of wood that goes everywhere with you.",
            description = "Laser-cut birch keychains engraved with your name, initials, a date or a short message. Light enough for everyday keys and sturdy enough to survive a pocket.",
            personalisationOptions = listOf("Name or initials", "Short message (up to 18 characters)", "Shape: tag, circle, hexagon, shield, heart or flower", "Decorative border or pattern"),
            featured = true,
        ),
        CatalogProduct(
            id = "engraved-bookmark",
            category = ProductCategory.Bookmark,
            name = "Engraved Bookmark",
            tagline = "Keep your place in style.",
            description = "Thin, smooth bookmarks with crisp engraving. A thoughtful gift for readers, teachers and book clubs.",
            personalisationOptions = listOf("Name or quote", "Classic or arched top", "Leaf, star or wave pattern"),
        ),
        CatalogProduct(
            id = "gaming-desk-decoration",
            category = ProductCategory.GamingDecor,
            name = "Gaming Desk Decoration",
            tagline = "Level up your setup.",
            description = "Desk pieces inspired by controllers, pixels and power-ups, engraved with your gamertag. Original Woodimension designs only.",
            personalisationOptions = listOf("Gamertag", "Controller or pixel heart", "Slot-in stand base"),
            featured = true,
        ),
        CatalogProduct(
            id = "wooden-phone-stand",
            category = ProductCategory.PhoneStand,
            name = "Wooden Phone Stand",
            tagline = "Hands-free, warm and tidy.",
            description = "A slot-together stand that holds phones in portrait or landscape. Fits most phones, including many with cases.",
            personalisationOptions = listOf("Engraved name", "Front panel pattern", "Slot-together kickstand with a phone ledge"),
        ),
        CatalogProduct(
            id = "miniature-sign",
            category = ProductCategory.MiniSign,
            name = "Miniature Personalised Sign",
            tagline = "Small sign, big personality.",
            description = "Tiny signs for desks, doors and shelves. Perfect for a room name, a motto or a small business counter.",
            personalisationOptions = listOf("Text up to two lines", "Hanging hole or slot-in stand"),
        ),
        CatalogProduct(
            id = "layered-wall-art",
            category = ProductCategory.WallArt,
            name = "Layered 3D Wall Art",
            tagline = "Depth you can feel.",
            description = "Several laser-cut layers stacked to create depth and shadow. Landscapes, skylines and custom scenes.",
            personalisationOptions = listOf("Mountains or city skyline", "Three layers on a back plate", "Optional name or date"),
            featured = true,
        ),
        CatalogProduct(
            id = "name-stand",
            category = ProductCategory.NameStand,
            name = "Personalised Name Stand",
            tagline = "Your name, standing proud.",
            description = "Freestanding name plaques for desks, shelves and nurseries. The engraved plaque slots into a matching base: no glue needed.",
            personalisationOptions = listOf("Name or word", "Classic or arched top", "Engraved pattern"),
            featured = true,
        ),
        CatalogProduct(
            id = "wooden-coaster",
            category = ProductCategory.Coaster,
            name = "Personalised Coaster",
            tagline = "Protect tables, beautifully.",
            description = "Round, square or hexagon coasters with engraved initials or patterns. Sold individually or as sets.",
            personalisationOptions = listOf("Initials or short text", "Shape", "Pattern"),
            featured = true,
        ),
        CatalogProduct(
            id = "photo-frame",
            category = ProductCategory.PhotoFrame,
            name = "Custom Photo Frame",
            tagline = "Frame the moments that matter.",
            description = "Wooden frames with engraved names, dates or messages around the border.",
            personalisationOptions = listOf("Engraved message", "Landscape or portrait (6 × 4 in photo)", "Pattern"),
        ),
        CatalogProduct(
            id = "model-kit",
            category = ProductCategory.ModelKit,
            name = "Wooden 3D Model Kit",
            tagline = "Build something beautiful.",
            description = "Press-out pieces that slot together into a 3D model. No glue needed for most kits.",
            personalisationOptions = listOf("Engraved name plate", "Difficulty level"),
        ),
        CatalogProduct(
            id = "desk-organiser",
            category = ProductCategory.DeskOrganiser,
            name = "Desk Organiser",
            tagline = "A home for pens, cables and cards.",
            description = "Compact organisers with compartments for stationery and a phone slot. Engrave a name on the front panel.",
            personalisationOptions = listOf("Engraved name on the front panel", "Pattern"),
        ),
        CatalogProduct(
            id = "christmas-ornament",
            category = ProductCategory.ChristmasOrnament,
            name = "Personalised Christmas Ornament",
            tagline = "Make the tree yours.",
            description = "Snowflakes, baubles and stars engraved with names and years. A favourite for first Christmases and family sets.",
            personalisationOptions = listOf("Name and year", "Bauble, star or tree", "Ribbon colour"),
            featured = true,
            availability = ProductAvailability.Seasonal,
        ),
    )

    val announcements: List<Announcement> = listOf(
        Announcement(
            id = "spruce",
            title = "Introducing spruce",
            tag = "Coming soon",
            summary = "A pale, creamy softwood with a fine straight grain is joining birch.",
            body = "Spruce has a light, almost silky colour and a gentle, even grain that makes engraving look soft and natural. We're testing cutting and engraving settings in Woodimension Labs. You can already preview spruce in the Wood Library, and it will appear in Creative Studio when it's ready.",
            featured = true,
        ),
        Announcement(
            id = "ornaments",
            title = "Christmas ornaments are back",
            tag = "Seasonal",
            summary = "Snowflakes, stars and baubles with names and years.",
            body = "Personalised ornaments return for the festive season. Order early if you need them for a specific date.",
        ),
        Announcement(
            id = "registration",
            title = "Register your Woodimension pieces",
            tag = "New in app",
            summary = "Every product comes with a printed certificate and a unique code.",
            body = "Enter the code from your certificate to add the product to your collection, see its digital product passport and get care advice made for it.",
        ),
        Announcement(
            id = "winter-care",
            title = "Winter wood care",
            tag = "Wood care",
            summary = "Central heating dries wood. A few simple habits help.",
            body = "Keep wooden pieces away from radiators and stoves, and avoid moving them between very cold and very warm rooms. See Discover › Wood Care for step-by-step guides.",
        ),
    )

    val labs: List<LabsProject> = listOf(
        LabsProject(
            id = "spruce-trials",
            title = "Spruce material trials",
            status = LabsStatus.Testing,
            summary = "Finding the best cutting and engraving settings for spruce.",
            details = "Spruce is softer than birch plywood, so engraving can go deeper and edges can char differently. We're testing speeds, power and finishes before spruce becomes available.",
        ),
        LabsProject(
            id = "wall-art-v2",
            title = "Layered wall art, version 2",
            status = LabsStatus.Prototype,
            summary = "More layers, thinner cuts and optional colour washes.",
            details = "Early prototypes use up to seven layers. We're checking how well they hold up during shipping.",
        ),
        LabsProject(
            id = "3d-previews",
            title = "Interactive 3D previews",
            status = LabsStatus.Exploring,
            summary = "Rotate a product in 3D before you order it.",
            details = "A future version of Creative Studio could show designs in 3D. This is not available yet.",
        ),
        LabsProject(
            id = "virtual-shelves",
            title = "Virtual shelves and display rooms",
            status = LabsStatus.Exploring,
            summary = "Arrange your collection in a virtual room.",
            details = "Today you can place products on simple shelves in your collection. Richer display rooms are being explored.",
        ),
        LabsProject(
            id = "community-ideas",
            title = "Community product suggestions",
            status = LabsStatus.Planned,
            summary = "Suggest new products, with moderation.",
            details = "A moderated space for product ideas is planned. It will need an account and is not part of this version.",
        ),
    )
}
