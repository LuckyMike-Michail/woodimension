package com.woodimension.app.ui.profile

import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Interests
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Euro
import androidx.compose.material.icons.rounded.Redeem
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material3.FilledTonalButton
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import com.woodimension.app.ui.rememberScreenFade
import com.woodimension.app.ui.fadingContent
import com.woodimension.app.ui.fadingTopBar
import com.woodimension.app.ui.barColors
import com.woodimension.app.ui.paddingExceptTop
import com.woodimension.app.designsystem.component.CircleBackButton
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BorderStyle
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CallToAction
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RemoveCircle
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SwipeLeft
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Tablet
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** One change, as shown to users. */
private data class Change(val icon: ImageVector, val tone: IconTone, val title: String, val detail: String)

private data class ChangeSection(val title: String, val changes: List<Change>)

/** One version's changes. */
private data class Release(val version: String, val sections: List<ChangeSection>)

/**
 * What changed in each version, newest first, grouped as Added / Changed / Fixed / Removed.
 *
 * The in-app history may be prepared ahead of the public GitHub changelog.
 */
private val Releases: List<Release> by lazy {
    listOf(
        Release("1.6.3", Changes163),
        Release("1.6.2", Changes162),
        Release("1.6.1", Changes161),
        Release("1.6.0", Changes160),
        Release("1.5.0", Changes150),
        Release("1.4.1", Changes141),
        Release("1.3.0", Changes130),
        Release("1.2.0", Changes120),
        Release("1.1.0", Changes110),
        Release("1.0.0", Changes100),
        Release("0.14.1", Changes0141),
        Release("0.14.0", Changes0140),
        Release("0.13.2", Changes0132),
        Release("0.13.1", Changes0131),
        Release("0.13.0", Changes0130),
        Release("0.12.0", Changes0120),
        Release("0.11.0", Changes0110),
        Release("0.10.0", Changes0100),
        Release("0.9.1", Changes091),
        Release("0.9.0", Changes090),
        Release("0.8.2", Changes082),
        Release("0.8.1", Changes081),
        Release("0.8.0", Changes080),
        Release("0.7.0", Changes070),
        Release("0.6.0", Changes060),
        Release("0.5.0", Changes050),
        Release("0.4.1", Changes041),
        Release("0.4.0", Changes040),
        Release("0.3.5", Changes035),
        Release("0.3.4", Changes034),
        Release("0.3.3", Changes033),
        Release("0.3.0", Changes030),
        Release("0.2.9", Changes029),
        Release("0.2.8", Changes028),
        Release("0.2.7", Changes027),
        Release("0.2.6", Changes026),
        Release("0.2.5", Changes025),
        Release("0.2.1", Changes021),
        Release("0.2.0", Changes020),
        Release("0.1.5", Changes015),
        Release("0.1.4", Changes014),
        Release("0.1.3", Changes013),
        Release("0.1.2", Changes012),
    )
}

private val Changes163 = listOf(
    ChangeSection(
        "Changed",
        listOf(
            Change(Icons.Rounded.Waves, IconTone.Cyan, "A ripple for the theme shockwave",
                "Switching between light and dark (with the experimental theme shockwave on) now spreads like a drop landing in a pond: soft rings with fading streaks of light, and the old look melting away behind them, with no hard edge."),
        ),
    ),
    ChangeSection(
        "Fixed",
        listOf(
            Change(Icons.Rounded.Science, IconTone.Peach, "No flash when the theme changes",
                "The new theme no longer flashes across the whole screen for a moment before the ripple starts."),
        ),
    ),
)

private val Changes162 = listOf(
    ChangeSection(
        "Added",
        listOf(
            Change(Icons.Rounded.Watch, IconTone.Teal, "Your watch follows dark mode",
                "With Woodimension for Wear OS 0.5.6 and Match my phone on, your watch turns light or dark with this app. The watch also has its own Light mode, smoother scrolling and smoother Card swipe."),
        ),
    ),
)

private val Changes161 = listOf(
    ChangeSection(
        "Added",
        listOf(
            Change(Icons.Rounded.Watch, IconTone.Teal, "Open on phone",
                "With Woodimension for Wear OS 0.5.3: tap Open on a Shop product on your watch and its page opens here, ready to order. Tap Resume on one of your designs and it opens in Creative Studio."),
        ),
    ),
)

private val Changes160 = listOf(
    ChangeSection(
        "Added",
        listOf(
            Change(Icons.Rounded.Lightbulb, IconTone.Peach, "Ideas",
                "22 ready-made designs for every product: Christmas ornaments, teacher gifts, gamer decor, family signs and more, this season's first. Type a name, watch it update, then open it in Creative Studio."),
            Change(Icons.Rounded.Category, IconTone.Teal, "Basket",
                "On Review & request, add a design to your basket, choose how many, and send several designs as one request, with one price and one collection."),
            Change(Icons.Rounded.Lock, IconTone.Green, "Save on more pieces",
                "10% off for 3 or more pieces in one request, 15% for 5 or more, 20% for 10 or more. The basket shows the total and how many more pieces get the next discount."),
            Change(Icons.Rounded.Crop, IconTone.Lavender, "Real prices and ready times",
                "Every new product shows its real price (engraving your own photo adds €2), and you can see how long a request usually takes. Wall art and desk organisers take a little longer and can be ready separately."),
        ),
    ),
    ChangeSection(
        "Fixed",
        listOf(
            Change(Icons.Rounded.BugReport, IconTone.Blue, "Photo-only designs",
                "A design with just your photo and no text can now be sent."),
            Change(Icons.Rounded.BugReport, IconTone.Blue, "Drafts keep everything",
                "An unsaved keychain now keeps its size and personalised back when you come back to it."),
        ),
    ),
)

private val Changes150 = listOf(
    ChangeSection(
        "Added",
        listOf(
            Change(Icons.Rounded.Category, IconTone.Peach, "8 more products in Creative Studio",
                "Design name stands, gaming desk decorations, layered 3D wall art, Christmas ornaments, phone stands, mini signs, photo frames and desk organisers, each with its own shapes. Long names shrink to stay on one line."),
            Change(Icons.Rounded.AddPhotoAlternate, IconTone.Teal, "Your own photo",
                "Add a photo to a design, or to a keychain's personalised back, and see it engraved in sepia brown on the wood. Family, friends, pets and places are all welcome."),
            Change(Icons.Rounded.Crop, IconTone.Lavender, "Crop your photo",
                "Move and zoom the photo into its space on the piece, or fit the whole photo with plain wood around it. Crop it again any time."),
            Change(Icons.Rounded.Lock, IconTone.Blue, "Your photo stays yours",
                "Photos stay on your phone and are never uploaded. Each is checked on the phone for inappropriate content before it can be used. If you request the design, you send the photo yourself from the request's page, and Woodimension deletes it once your request ends."),
            Change(Icons.Rounded.Watch, IconTone.Green, "Woodimension for Wear OS 0.5.0",
                "Your watch gets the new Home (with the Christmas banner), the Shop with its filter, Discover, and your collection in a grid, a list or on a shelf with its lamp. Its ring now has Home, Collection, Discover, Shop and Settings, and My orders opens from Home."),
            Change(Icons.Rounded.Explore, IconTone.Lavender, "A tour on your watch",
                "A short guided tour shows what's on each tab of the watch. Take it again from the watch's Settings › Help."),
        ),
    ),
    ChangeSection(
        "Improved",
        listOf(
            Change(Icons.Rounded.Sync, IconTone.Teal, "More on your watch",
                "Your phone now also sends your paired watch the Shop's products, your latest designs and your badges. Like everything else, it goes straight to the watch and never to Woodimension."),
        ),
    ),
)

private val Changes141 = listOf(
    ChangeSection(
        "Added",
        listOf(
            Change(Icons.Rounded.Home, IconTone.Green, "A new Home",
                "A seasonal banner, your latest designs, shortcuts to keychains, coasters, bookmarks and desk decor, featured products side by side, and how it works. Resume your last design from the button at the bottom, and its arrow opens your other designs and your orders."),
            Change(Icons.Rounded.Edit, IconTone.Peach, "Customise Home",
                "Tap the pen at the top of Home to move, remove or add its parts."),
            Change(Icons.Rounded.AcUnit, IconTone.Blue, "A Christmas banner",
                "Lights, snow, a snowman and a cottage on a hill. It follows the time of day (sunrise, day, sunset and night), or pick a time with the clock button on the banner."),
            Change(Icons.Rounded.Storefront, IconTone.Teal, "The Shop",
                "Every product, including the ones on their way, with a filter for type, price, wood and availability. It takes Profile's place in the navigation bar; Profile opens from the round button at the top of Home."),
            Change(Icons.Rounded.Explore, IconTone.Lavender, "A tour of the app",
                "New users are offered a quick guided tour of Home after the welcome tour. Anyone can take it from Profile › Take the app tour."),
            Change(Icons.Rounded.Lightbulb, IconTone.Peach, "A lamp over your shelf",
                "Shelf lighting (Experimental) is now a lamp hanging over your display shelf, with dust floating in its light."),
        ),
    ),
    ChangeSection(
        "Improved",
        listOf(
            Change(Icons.Rounded.Interests, IconTone.Pink, "Livelier navigation pill",
                "The pill stands out from the page, its tabs are bolder, and the chosen tab's icon sits on one of 35 Material shapes, a new one each time. Grid, List and Shelf in My collection are joined buttons that react when you press them."),
            Change(Icons.Rounded.DarkMode, IconTone.Blue, "Dark mode fixes",
                "Buttons at the top of the screen (My orders, the pen, Filter) are no longer black in dark mode, and the Living animation always settles at the top or bottom of a page."),
        ),
    ),
)

private val Changes130 = listOf(
    ChangeSection(
        "Added",
        listOf(
            Change(Icons.Rounded.ViewInAr, IconTone.Green, "Real wood",
                "The Rounded tag keychain now shows real birch, photographed from Woodimension's own pieces, in all three sizes: in the Creative Studio preview, on the back, and in See it in your room. In AR, its edge looks like a real laser-cut edge: three dark plies with lighter glue lines between them. Other shapes follow soon."),
            Change(Icons.Rounded.Spa, IconTone.Teal, "Woodimension's care guide",
                "Caring for birch, and the care on every product page and piece passport, now come from Woodimension's own Birch Wood Care Guide, with advice for keychains, bookmarks and coasters. Discover has new care guides for each."),
            Change(Icons.Rounded.Notifications, IconTone.Peach, "Care reminders that fit the piece",
                "Keychains and coasters are reminded every month, with a wax or a fresh coat of finish every third time. Bookmarks are reminded every three months."),
        ),
    ),
)

private val Changes120 = listOf(
    ChangeSection(
        "Added",
        listOf(
            Change(Icons.Rounded.Straighten, IconTone.Green, "Real keychain sizes",
                "Keychains now come in Small (6.1 × 3.4 cm), Medium (8.3 × 4.6 cm) and Large (10.4 × 5.8 cm), 3 mm birch. Pick one in Creative Studio, next to the shape. Every shape fits its size, and the preview, AR and Woodimension's laser files all use the real measurements."),
            Change(Icons.Rounded.Euro, IconTone.Peach, "Real prices",
                "Keychains show their price instead of an estimate: Small €5, Medium €7, Large €10, Shield, Heart and Flower €1 more. Paid when you collect."),
            Change(Icons.Rounded.Verified, IconTone.Teal, "The back of your keychain",
                "Every keychain has the Woodimension logo on its back. For €2 more you can personalise the back: the logo on one side, a short line, and your text or a picture opposite. See it in Creative Studio's new Back section."),
        ),
    ),
    ChangeSection(
        "Fixed",
        listOf(
            Change(Icons.Rounded.ViewInAr, IconTone.Blue, "AR pieces sit on the table",
                "In See it in your room, a piece could float above the table, or sink into it. The phone sometimes thought there was a surface right in front of it; those are now ignored, so the piece rests flat on the real table. Hold the phone at least 20 cm away."),
        ),
    ),
)

private val Changes110 = listOf(
    ChangeSection(
        "Added",
        listOf(
            Change(Icons.Rounded.Swipe, IconTone.Green, "Swipe between tabs",
                "Swipe sideways on a tab to move to the next one, in your page transition. The page follows your finger: halfway is half the animation, and it only changes when you let go. Turn it on in Appearance › Navigation bar."),
            Change(Icons.Rounded.Watch, IconTone.Teal, "Woodimension for Wear OS 0.4.0",
                "Your watch gets the phone's animations: the ring's bubble moves in your navigation bar style (Calm, Bouncy, Jelly, Liquid, Hop or Magnet, which you can drag), and tabs change with your page transition. An Animations screen on the watch shows them all."),
            Change(Icons.Rounded.Watch, IconTone.Peach, "More of Appearance on your watch",
                "Font, button borders, highlight strength, animation strength and performance, all following your phone with Match my phone, or chosen on the watch. Its Settings are now grouped into Appearance, Motion and haptics, and Navigation."),
            Change(Icons.Rounded.Watch, IconTone.Green, "Ring or swipe on your watch",
                "Prefer swiping? Choose Swipe between screens in the watch's Settings › Navigation: the ring goes, page dots appear, and the page follows your finger until you let go."),
            Change(Icons.Rounded.Watch, IconTone.Blue, "Where am I?",
                "For a moment after you open a screen, its name shows at the top of the watch in the clock's place, then melts back into the clock. You can turn it off in the watch's Settings."),
        ),
    ),
)

private val Changes100 = listOf(
    ChangeSection(
        "Woodimension 1.0",
        listOf(
            Change(Icons.Rounded.Verified, IconTone.Green, "No longer a beta",
                "Thank you for trying Woodimension while it was being built. Designing, requesting and following orders, registering and gifting pieces, the watch app and the website now all work together, so this is version 1.0. Updates carry on as before."),
            Change(Icons.Rounded.Verified, IconTone.Teal, "Still collects no data from you",
                "No account, no ads, no analytics, no tracking. Only what you choose to send reaches Woodimension."),
        ),
    ),
    ChangeSection(
        "Fixed",
        listOf(
            Change(Icons.Rounded.Verified, IconTone.Blue, "No more out-of-date notice on Home",
                "Home could still say that online registration and ordering weren't connected yet. They are, so the notice is gone (the demo app still explains that it uses sample data)."),
        ),
    ),
)

private val Changes0141 = listOf(
    ChangeSection(
        "Changed",
        listOf(
            Change(Icons.Rounded.TextFields, IconTone.Peach, "Your preview matches the engraving",
                "Engraving text now uses fixed fonts built into the app, the same ones Woodimension engraves with, and breaks onto two lines the same way. Your designs keep their style; the letters may look slightly different."),
        ),
    ),
    ChangeSection(
        "Fixed",
        listOf(
            Change(Icons.Rounded.Watch, IconTone.Teal, "Smooth tab changes on your watch",
                "Woodimension for Wear OS 0.3.1: switching tabs no longer blanks the screen or shows two rings. The ring's highlight springs to the new tab while the content slides gently towards it."),
            Change(Icons.Rounded.Watch, IconTone.Blue, "\"Updated\" stays current",
                "On the watch, \"Updated … ago\" now keeps itself current while you look at it."),
        ),
    ),
)

private val Changes0140 = listOf(
    ChangeSection(
        "Added",
        listOf(
            Change(Icons.Rounded.Watch, IconTone.Teal, "Woodimension for Wear OS 0.3.0",
                "\"Your piece is ready!\" pops up on your watch with a buzz, with one tap to the pickup code. Each order shows its history and a small preview of your design."),
            Change(Icons.Rounded.Animation, IconTone.Peach, "Your watch moves like your phone",
                "The watch's animations follow your phone's animation strength and navigation bar style, a little gentler on the wrist."),
        ),
    ),
    ChangeSection(
        "Fixed",
        listOf(
            Change(Icons.Rounded.Watch, IconTone.Blue, "A clearer tile",
                "The progress ring around the watch tile was nearly invisible; finished steps now show in colour."),
        ),
    ),
)

private val Changes0132 = listOf(
    ChangeSection(
        "Changed",
        listOf(
            Change(Icons.Rounded.AutoAwesome, IconTone.Peach, "Whole stars and dots",
                "In Creative Studio, star and dot patterns are placed only where they fit whole on the piece, never cut off by the edge or over the hole. Your preview matches exactly what Woodimension engraves."),
        ),
    ),
)

private val Changes0131 = listOf(
    ChangeSection(
        "Added",
        listOf(
            Change(Icons.Rounded.Email, IconTone.Teal, "Email Woodimension",
                "Help & support has an Email us button, Send diagnostics can email a report you've reviewed, and order requests can be emailed with their PDF. Your own email app opens, and nothing goes until you press Send. An email shows Woodimension your address; in-app messages stay anonymous."),
        ),
    ),
)

private val Changes0130 = listOf(
    ChangeSection(
        "Added",
        listOf(
            Change(Icons.Rounded.Animation, IconTone.Peach, "A new Animations screen",
                "Profile › Appearance › Animations shows every navigation bar animation and page transition, each playing a demo of itself. Tap one to use it."),
            Change(Icons.Rounded.CallToAction, IconTone.Teal, "Liquid, Hop and Magnet",
                "Three new ways for the navigation bar to move: a capsule that flows like a drop, one that hops to the new tab, and one you can flick along the bar into place with a magnet."),
            Change(Icons.Rounded.ViewCarousel, IconTone.Blue, "Card swipe, Depth stack, Expand and Living",
                "Four new page transitions: a deck of cards you pull off sideways, screens that stack, screens that grow from where you tapped, and springy pages that build in. They follow your finger when you swipe back."),
        ),
    ),
)

private val Changes0120 = listOf(
    ChangeSection(
        "Added",
        listOf(
            Change(Icons.Rounded.ViewInAr, IconTone.Teal, "See it in your room",
                "In Creative Studio, place your keychain, bookmark or coaster on a real table at its real size, then turn it or move it. It rests on the surface with a soft shadow and holds still. The camera is used only on that screen, and nothing is recorded, saved or sent."),
            Change(Icons.Rounded.LightMode, IconTone.Peach, "A light check",
                "A small chip tells you if the room is bright enough, with tips for the steadiest view. More light keeps the piece from wobbling."),
        ),
    ),
)

private val Changes0110 = listOf(
    ChangeSection(
        "Added",
        listOf(
            Change(Icons.Rounded.Watch, IconTone.Teal, "A new Woodimension for Wear OS",
                "Woodimension for Wear OS 0.2.0 has a new look, a floating half ring to move between screens, a welcome tour and a hands-on guide, a watch face complication and a better tile with a Pickup code button."),
            Change(Icons.Rounded.Edit, IconTone.Peach, "Your watch can match your phone",
                "Your watch can follow this phone's colour theme, text size, bold text, reduced motion and haptics (Match my phone, on by default), or you choose on the watch."),
        ),
    ),
)

private val Changes0100 = listOf(
    ChangeSection(
        "Changed",
        listOf(
            Change(Icons.Rounded.Lock, IconTone.Blue, "Safer pickups",
                "An order that's ready to collect now has a one-time pickup code inside its QR code, on your phone and your watch. Woodimension scans it and checks your piece with you before handing it over, so nobody else can collect it."),
        ),
    ),
)

private val Changes091 = listOf(
    ChangeSection(
        "Changed",
        listOf(
            Change(Icons.Rounded.Edit, IconTone.Peach, "Demo is called Woodimension Demo",
                "The demo app, its widget, the demo watch app and its tile are now named \"Woodimension Demo\", so you can tell them from the real Woodimension at a glance."),
        ),
    ),
)

private val Changes090 = listOf(
    ChangeSection(
        "Added",
        listOf(
            Change(Icons.Rounded.Watch, IconTone.Teal, "Woodimension for Wear OS",
                "A small watch app: your orders (with the pickup code), your collection and news on your wrist, plus a tile with your latest order. Pair it in Profile › Wear OS watch by typing the code your watch shows."),
            Change(Icons.Rounded.Lock, IconTone.Blue, "Straight from your phone",
                "Your watch gets a read-only copy over Wear OS's own phone–watch link. Nothing goes through Woodimension, your private registration codes are never sent, and unpairing wipes the copy on the watch."),
        ),
    ),
)

private val Changes082 = listOf(
    ChangeSection(
        "Fixed",
        listOf(
            Change(Icons.Rounded.Edit, IconTone.Peach, "Your own cancel",
                "When you cancel a request, \"Cancelled by you.\" now stays on its timeline instead of showing as a message from Woodimension."),
        ),
    ),
)

private val Changes081 = listOf(
    ChangeSection(
        "Fixed",
        listOf(
            Change(Icons.Rounded.Verified, IconTone.Teal, "Serial numbers for registered pieces",
                "Pieces registered with Woodimension now get their public serial number, so their passport shows it, NFC tags can be written and a gift keeps it. Pieces you registered earlier get theirs the next time the app opens."),
            Change(Icons.Rounded.Speed, IconTone.Peach, "More patient with the server",
                "Registering and gifting now wait longer for Woodimension's service to answer, and say it can take a moment, instead of giving up too soon."),
            Change(Icons.Rounded.Edit, IconTone.Blue, "Register screen",
                "The note under the code box no longer says registration is still being developed: it explains how your code is checked."),
        ),
    ),
)

private val Changes080 = listOf(
    ChangeSection(
        "Added",
        listOf(
            Change(Icons.Rounded.Redeem, IconTone.Peach, "Give a piece as a gift, for real",
                "Give this piece to someone now works with Woodimension's service: they enter your gift code and the piece moves to their collection with its own new code. Your private code is sent once to check the piece is yours, as when you registered it."),
            Change(Icons.Rounded.Tablet, IconTone.Blue, "Foldables",
                "Half open like a laptop or a book, Creative Studio puts the preview on one side of the fold and the controls on the other, and the catalogue splits at the fold."),
            Change(Icons.Rounded.Dashboard, IconTone.Teal, "Widget preview",
                "The widget picker shows what the Woodimension widget looks like."),
        ),
    ),
)

private val Changes070 = listOf(
    ChangeSection(
        "Added",
        listOf(
            Change(Icons.Rounded.Dashboard, IconTone.Peach, "Home-screen widget",
                "Your latest order in progress, or your next care reminder, right on your home screen. Tap it to open the order or piece. It follows dark mode and your wallpaper colours."),
            Change(Icons.Rounded.Notifications, IconTone.Teal, "Update reminders",
                "Check for updates › Update reminders: get one notification 1 day or 1 week after a new version is out. Off unless you choose it; checked at most once a day."),
            Change(Icons.Rounded.Tablet, IconTone.Blue, "Bigger screens",
                "On tablets and unfolded phones the catalogue shows the product beside the list, and the shelf shows two shelves side by side."),
        ),
    ),
    ChangeSection(
        "Changed",
        listOf(
            Change(Icons.Rounded.SwipeLeft, IconTone.Lavender, "Calmer loading",
                "With Reduce motion or Android's Remove animations on, the loading shape stays still."),
        ),
    ),
)

private val Changes060 = listOf(
    ChangeSection(
        "Added",
        listOf(
            Change(Icons.Rounded.Inventory2, IconTone.Peach, "Collection QR code",
                "An order that's ready to collect shows a QR code to present at pickup. It holds only the order reference, works offline, and goes full screen and bright."),
            Change(Icons.Rounded.Redeem, IconTone.Purple, "Give a piece as a gift",
                "Give a registered piece to someone with a one-time gift code; they enter it and it joins their collection, passport and all. Only the public serial number is sent."),
            Change(Icons.Rounded.Favorite, IconTone.Lavender, "Gift versions",
                "Share a design or a passport as a gift: it says \"Made for you\", without the reference, badge or price."),
            Change(Icons.Rounded.Nfc, IconTone.Teal, "NFC passport tags",
                "Tap a piece's NFC tag to open its passport, or write a tag from a passport. Tags hold only the public serial number. Hidden on phones without NFC."),
        ),
    ),
    ChangeSection(
        "Fixed",
        listOf(
            Change(Icons.Rounded.TouchApp, IconTone.Blue, "Opening the right screen",
                "A link or notification that opens the app from closed now goes to the right screen instead of Home."),
        ),
    ),
)

private val Changes050 = listOf(
    ChangeSection(
        "Added",
        listOf(
            Change(Icons.Rounded.Euro, IconTone.Peach, "Live price estimate",
                "Creative Studio shows an estimated price as you design, inside the product's price range. Woodimension still confirms the final price."),
            Change(Icons.Rounded.Straighten, IconTone.Teal, "Sizes and friendly warnings",
                "See the approximate size of your piece, and get a heads-up when text is cut off, split over two lines, too small, or too close to the edge or hole."),
            Change(Icons.Rounded.ZoomIn, IconTone.Purple, "Engraving close-up",
                "Pinch to zoom into the engraving, and compare Light, Medium and Deep side by side."),
            Change(Icons.Rounded.Visibility, IconTone.Blue, "Show at real size",
                "See your design on screen at its approximate real size, with a ruler to check it. No camera needed."),
            Change(Icons.Rounded.Compare, IconTone.Lavender, "Compare designs",
                "My designs › Compare puts up to three saved designs side by side. Pick one to see it in each wood."),
            Change(Icons.Rounded.Tune, IconTone.Periwinkle, "Centimetres or inches",
                "Appearance › Measurements chooses how sizes are shown, in Creative Studio and on product pages."),
        ),
    ),
)

private val Changes041 = listOf(
    ChangeSection(
        "Added",
        listOf(
            Change(Icons.Rounded.Lightbulb, IconTone.Peach, "Request a feature",
                "Have an idea for Woodimension? Profile › Request a feature (or the button in Help & support) opens a short form. Woodimension receives only what you type and press Send on, and you can delete it whenever you like."),
        ),
    ),
    ChangeSection(
        "Changed",
        listOf(
            Change(Icons.Rounded.SupportAgent, IconTone.Teal, "Feature request topic",
                "The Suggestion topic in Help & support is now called Feature request."),
        ),
    ),
)

private val Changes040 = listOf(
    ChangeSection(
        "Our promise",
        listOf(
            Change(Icons.Rounded.Verified, IconTone.Green, "Woodimension collects no data from you",
                "No analytics, no tracking, no automatic crash or diagnostics reports and no usage statistics. Only what you start yourself ever reaches Woodimension, and nothing else is attached to it. Read the full details in Profile › About › Privacy information."),
        ),
    ),
    ChangeSection(
        "Added",
        listOf(
            Change(Icons.Rounded.SupportAgent, IconTone.Teal, "Help & support",
                "Profile › Help & support lets you write to Woodimension. It's optional, and Woodimension receives only what you type and press Send on. You can read replies in the app, delete a conversation whenever you like, and closed ones are deleted after 90 days."),
            Change(Icons.Rounded.Notifications, IconTone.Cyan, "Replies to your messages",
                "A new notification kind, Replies to your messages, in Profile › Notifications. It never shows what the reply says."),
            Change(Icons.Rounded.Campaign, IconTone.Peach, "Notices from Woodimension",
                "If Woodimension needs to tell everyone something, or a newer version is out, a card appears on Home. It only reads; it sends nothing about you."),
            Change(Icons.Rounded.Science, IconTone.Lavender, "Labs, live",
                "Woodimension Labs now shows projects Woodimension publishes, and keeps the built-in ones until then."),
        ),
    ),
    ChangeSection(
        "Changed",
        listOf(
            Change(Icons.Rounded.Palette, IconTone.Peach, "A new app icon",
                "Woodimension has a new icon: a wooden W in three woods on dark green. The demo build uses it too, and Android's themed icons get a matching silhouette."),
            Change(Icons.Rounded.Cloud, IconTone.Blue, "A clearer Privacy page",
                "It now says exactly what is and isn't collected, including a new section \"What Woodimension does not collect\"."),
            Change(Icons.Rounded.BugReport, IconTone.Peach, "Problem reports stay on your phone",
                "Send diagnostics copies a report for you to send yourself. The app never uploads it, and Woodimension's service refuses reports."),
        ),
    ),
)

private val Changes035 = listOf(
    ChangeSection(
        "Added",
        listOf(
            Change(Icons.Rounded.TextFields, IconTone.Purple, "Choose your font",
                "Appearance › Font: Google Sans Flex Rounded (the new default), Google Sans Flex, your System font or Serif. Each is shown in its own font."),
            Change(Icons.Rounded.FormatBold, IconTone.Peach, "Bold text",
                "A switch under Font that steps every text weight up for a heavier, punchier look."),
            Change(Icons.Rounded.Animation, IconTone.Lavender, "A fresh shape every visit",
                "The letter badge on Profile and the spinning logo on Home take a different shape each time you open them. The logo turns at the same speed whichever it is."),
            Change(Icons.Rounded.HowToVote, IconTone.Teal, "Open poll on Home",
                "When a poll is waiting for your vote, a card on Home takes you to it in Woodimension Labs."),
        ),
    ),
    ChangeSection(
        "Changed",
        listOf(
            Change(Icons.Rounded.Campaign, IconTone.Green, "News arrives while you use the app",
                "Home, Discover and Labs pick up new posts as they come in and refresh when you open them, instead of waiting for the next launch."),
            Change(Icons.Rounded.TextFields, IconTone.Blue, "Google Sans Flex is bundled",
                "The app now carries its brand font, so it looks the same on every phone. This makes the app a little bigger."),
        ),
    ),
)

private val Changes034 = listOf(
    ChangeSection(
        "Added",
        listOf(
            Change(Icons.Rounded.Cloud, IconTone.Blue, "Connected to Woodimension",
                "Requests you send now reach Woodimension, and you can follow the order, see updates and cancel a request before it's approved. Nothing is shown as sent until Woodimension has it."),
            Change(Icons.Rounded.Verified, IconTone.Green, "Verified registration",
                "Type the code from your certificate and Woodimension checks it. Each code works once, and your private code is never shared or exported."),
            Change(Icons.Rounded.Campaign, IconTone.Peach, "News from Woodimension",
                "Posts from the workshop appear in Discover and on Home, and are kept for offline."),
            Change(Icons.Rounded.HowToVote, IconTone.Lavender, "Real community polls",
                "Vote once, anonymously, in the polls in Woodimension Labs. Results show when Woodimension shares them."),
            Change(Icons.Rounded.Notifications, IconTone.Teal, "Optional notifications",
                "Choose News, Polls and order updates in Profile › Notifications. Nothing is sent until you switch them on, and order updates never name your product or price."),
            Change(Icons.Rounded.Inventory2, IconTone.Cyan, "Online catalogue",
                "Products Woodimension publishes appear in the catalogue. The built-in samples stay until then."),
        ),
    ),
    ChangeSection(
        "Changed",
        listOf(
            Change(Icons.Rounded.ScreenRotation, IconTone.Green, "Floating bar on tablets",
                "On a tablet, the floating pill now follows your Navigation bar choices (bottom or side). The Classic style still uses the side rail."),
            Change(Icons.Rounded.SystemUpdate, IconTone.Blue, "Irish dates",
                "Dates are shown day first, like 12-12-2026."),
        ),
    ),
)

private val Changes033 = listOf(
    ChangeSection(
        "Added",
        listOf(
            Change(Icons.Rounded.Animation, IconTone.Peach, "Pill animation presets",
                "Calm, Bouncy or Jelly for the navigation pill, in Appearance › Navigation bar. Jelly squishes tabs when pressed, stretches the capsule as it moves and pops the icon. A sample bar lets you try each one."),
            Change(Icons.Rounded.Animation, IconTone.Lavender, "Page transitions",
                "Slide, Fade or the new Zoom, which zooms in when you go to a tab on the right and out when you go to one on the left."),
            Change(Icons.Rounded.Waves, IconTone.Teal, "Animation strength",
                "A 12-step slider from Softer to Rougher for every spring in the app. The middle keeps the app as it was."),
            Change(Icons.Rounded.Science, IconTone.Cyan, "Theme shockwave (experimental)",
                "Switching between light and dark zooms the content out and blurs it, then a thick glowing wave crosses the screen over three seconds. Turn it on in Settings › Experimental features."),
            Change(Icons.Rounded.SystemUpdate, IconTone.Blue, "What's new in the update",
                "The Check for updates screen shows what changed in every release newer than yours, instead of opening GitHub."),
            Change(Icons.Rounded.ScreenRotation, IconTone.Green, "Clear of the camera cutout",
                "The navigation pill and screens stay clear of the camera, even on phones that draw under it without reporting it."),
        ),
    ),
    ChangeSection(
        "Changed",
        listOf(
            Change(Icons.Rounded.CallToAction, IconTone.Blue, "Landscape side bar rebuilt",
                "It now matches the bottom pill: the name sits under the selected icon, it moves with the same springs, and the selected name is a little larger. Screens run the full width and slide behind it."),
            Change(Icons.Rounded.Save, IconTone.Peach, "Saved-as-PDF requests",
                "A request saved as a PDF no longer says it was sent to Woodimension."),
        ),
    ),
    ChangeSection(
        "Removed",
        listOf(
            Change(Icons.Rounded.Tune, IconTone.Pink, "The old side-bar look",
                "The horizontal side pill, the padding that cut rows off beside it, and the What's new link to GitHub are gone."),
        ),
    ),
)

private val Changes030 = listOf(
    ChangeSection(
        "Added",
        listOf(
            Change(Icons.Rounded.Storage, IconTone.Green, "Your data",
                "Profile › Your data exports everything on your phone (designs with pictures, collection and shelf, passports, badges, orders and settings) to one .zip file you can read, restores it, and can delete it all. Private registration codes are left out unless you switch them on."),
            Change(Icons.Rounded.Save, IconTone.Blue, "Send a request without the online service",
                "Review & request can save your request as a one-page PDF, and email it once Woodimension's orders address is set. It's kept in My orders as sent by email or saved as a PDF; its tracking won't update by itself until the online service exists."),
            Change(Icons.Rounded.Spa, IconTone.Teal, "Wood care guides and reminders",
                "Each wood has a care guide, from a piece's passport and from My collection. Switch on care reminders for a piece and your phone reminds you, even after a restart or an update. Following reminders counts toward the Wood Care Expert badge."),
            Change(Icons.Rounded.Tune, IconTone.Lavender, "Care reminders notifications",
                "A new Care reminders kind in Settings › Notifications turns all of them on or off."),
        ),
    ),
)

private val Changes029 = listOf(
    ChangeSection(
        "Changed",
        listOf(
            Change(Icons.Rounded.TouchApp, IconTone.Green, "Round back buttons everywhere",
                "The catalogue, product pages, your products and passports, wood pages, care guides, Labs, orders, badges, Navigation bar, registration and Review & request now have the round back button, with more room before the title."),
            Change(Icons.Rounded.AutoAwesome, IconTone.Lavender, "Fading interfaces on every screen",
                "With the experiment on, content on every screen now softly blurs and fades into the top bar as you scroll."),
        ),
    ),
)

private val Changes028 = listOf(
    ChangeSection(
        "Added",
        listOf(
            Change(Icons.Rounded.AutoAwesome, IconTone.Lavender, "Fading interfaces (experimental)",
                "Turn it on in Settings › Experimental features: on the tabs and most Settings screens, content softly blurs and fades into the top bar as you scroll."),
            Change(Icons.Rounded.ScreenRotation, IconTone.Blue, "Choose the pill's end",
                "With the bar on the side in landscape, keep it at the top of the phone by the camera, or move it to the bottom, away from it. In Appearance › Navigation bar."),
            Change(Icons.Rounded.NewReleases, IconTone.Peach, "A tidier What's new",
                "This screen opens on the newest version. Show all versions and their features, at the bottom, brings back the rest."),
        ),
    ),
    ChangeSection(
        "Changed",
        listOf(
            Change(Icons.Rounded.TouchApp, IconTone.Green, "Round back buttons",
                "Settings screens have a round back button, with a little more room before the title."),
            Change(Icons.Rounded.CallToAction, IconTone.Blue, "Bolder pill bar",
                "Tab names in the pill are bold, and on the side pill the selected name now sits inside its bubble."),
        ),
    ),
    ChangeSection(
        "Fixed",
        listOf(
            Change(Icons.Rounded.Tablet, IconTone.Peach, "No more block behind the side pill",
                "In landscape, a square block showed behind the sideways pill. The strip beside it now matches the screen."),
        ),
    ),
)

private val Changes027 = listOf(
    ChangeSection(
        "Added",
        listOf(
            Change(Icons.Rounded.Speed, IconTone.Green, "Frame rate for each preset",
                "Quality uses your screen's full rate (up to 120 or 90 fps), Balanced 60 fps and Performance 30 fps. See it under Profile › Performance."),
        ),
    ),
    ChangeSection(
        "Changed",
        listOf(
            Change(Icons.Rounded.Tune, IconTone.Blue, "Balanced",
                "The Default preset is now called Balanced, and new installs start on it. If you updated, you keep the preset you had."),
            Change(Icons.Rounded.AutoAwesome, IconTone.Lavender, "Quicker welcome tour",
                "On first launch the progress line now comes in with the text after 2 seconds, and Next follows after 3."),
        ),
    ),
    ChangeSection(
        "Fixed",
        listOf(
            Change(Icons.Rounded.Bolt, IconTone.Peach, "Tour rests when idle",
                "The welcome tour's turning shape and wavy progress line now pause 10 seconds after your last touch, like the rest of the app, to save battery."),
        ),
    ),
)

private val Changes026 = listOf(
    ChangeSection(
        "Changed",
        listOf(
            Change(Icons.Rounded.AutoAwesome, IconTone.Lavender, "A welcoming first page",
                "On first launch the welcome tour builds up one piece at a time: the logo, then the title, the text, the progress line and Next. Skip is there from the start, and a tap shows everything at once."),
            Change(Icons.Rounded.SwipeLeft, IconTone.Blue, "Smoother Back button",
                "In the welcome tour, Back now fades in from the bottom-left corner with a small bounce instead of appearing all at once."),
        ),
    ),
)

private val Changes025 = listOf(
    ChangeSection(
        "Added",
        listOf(
            Change(Icons.Rounded.Save, IconTone.Peach, "Review & request",
                "Review a design (preview, wood, size, estimated price, reference) and send it as a manufacturing request. It becomes an order only when Woodimension approves the design and confirms the price."),
            Change(Icons.Rounded.Dashboard, IconTone.Blue, "My orders and tracking",
                "Drafts, requests and orders grouped by status, with a segmented progress bar, a manufacturing timeline and messages from Woodimension. Saved copies work offline."),
            Change(Icons.Rounded.Verified, IconTone.Teal, "Woodimension Passport",
                "Each registered piece gets a digital passport with its public serial number. Share it as an image; your private registration code is never included."),
            Change(Icons.Rounded.CollectionsBookmark, IconTone.Green, "Grid, list and display shelf",
                "My collection now has three views, including a birch or spruce shelf you arrange yourself, plus official collections and their progress."),
            Change(Icons.Rounded.EmojiEvents, IconTone.Purple, "Six new badges",
                "From Concept to Reality, Material Explorer, Personal Touch, Collection Complete, Early Explorer and Wood Care Expert, each with its own detail page."),
            Change(Icons.Rounded.Science, IconTone.Lavender, "Labs polls and experiments",
                "Community polls (live voting opens with Woodimension's service), development progress for each project, and optional experimental features in Settings."),
            Change(Icons.Rounded.Vibration, IconTone.Cyan, "Notification choices",
                "Pick which notifications you'd like. Nothing promotional, and order details stay hidden on the lock screen."),
            Change(Icons.Rounded.Speed, IconTone.Green, "Three animation modes",
                "Performance now offers Quality, Default and Performance. Default keeps every effect with calmer, quicker buttons and cards."),
            Change(Icons.Rounded.Restore, IconTone.Peach, "Undo, redo and reset in Studio",
                "Step back through edits (a whole drag or a run of typing is one step), or reset the design. Reset asks first if there are unsaved changes."),
            Change(Icons.Rounded.Dashboard, IconTone.Blue, "Responsive Home stats",
                "The Products, Designs and Badges tiles now rearrange more comfortably on smaller phones."),
        ),
    ),
    ChangeSection(
        "Changed",
        listOf(
            Change(Icons.Rounded.Palette, IconTone.Purple, "Creative Studio comes first",
                "The Home floating action now opens Creative Studio. Product registration remains available lower on Home and in the collection flow."),
            Change(Icons.Rounded.CloudOff, IconTone.Teal, "Offline-first status",
                "A note on Home explains what works offline and what waits for Woodimension's online service. Close it once you've read it."),
            Change(Icons.Rounded.Lock, IconTone.Blue, "Safer links and connections",
                "Update links only open if they really lead to GitHub, and the app refuses unencrypted connections."),
            Change(Icons.Rounded.Visibility, IconTone.Lavender, "Clearer catalogue artwork",
                "Placeholder product illustrations are now labelled as sample artwork directly on catalogue cards."),
        ),
    ),
    ChangeSection(
        "Fixed",
        listOf(
            Change(Icons.Rounded.Save, IconTone.Green, "Unsaved Studio work",
                "Starting a new design or opening another saved design now checks the current unsaved state reliably before replacing it."),
            Change(Icons.Rounded.Lock, IconTone.Teal, "Registration codes kept private",
                "Collection cards and the registration screen show the public serial number instead of the private registration code."),
        ),
    ),
)

private val Changes021 = listOf(
    ChangeSection(
        "Changed",
        listOf(
            Change(Icons.Rounded.SystemUpdate, IconTone.Green, "Updates screen line",
                "The squiggle on the Updates screen is now the welcome tour's wavy progress line, sliding along while it checks."),
        ),
    ),
    ChangeSection(
        "Fixed",
        listOf(
            Change(Icons.Rounded.SystemUpdate, IconTone.Cyan, "Check for updates shape",
                "Shapes no longer look stretched, and when checking ends the shape turns upright and rests in its original form."),
            Change(Icons.Rounded.Restore, IconTone.Teal, "Smoother turning",
                "The slow spin no longer stops each time the shape changes."),
        ),
    ),
)

private val Changes020 = listOf(
    ChangeSection(
        "Added",
        listOf(
            Change(Icons.Rounded.AutoAwesome, IconTone.Lavender, "Welcome tour",
                "A short introduction on first launch. Skip it any time, and replay it from Profile › Settings › Replay introduction."),
            Change(Icons.Rounded.Edit, IconTone.Purple, "Rename and duplicate designs",
                "From My designs in Studio or Saved designs in Profile. Deleting still asks first."),
            Change(Icons.Rounded.Tune, IconTone.Peach, "Design summary and references",
                "Studio lists everything you've chosen, and each saved design gets a reference like WDD-7F3K-92QD for your records."),
            Change(Icons.Rounded.Save, IconTone.Green, "Export a preview image",
                "Share a picture of your design. It's a preview, not an order."),
            Change(Icons.Rounded.RemoveCircle, IconTone.Cyan, "Dismissible news",
                "Home news cards are compact: tap to expand, × to dismiss. Dismissed news stays in Woodimension Labs."),
            Change(Icons.Rounded.Dashboard, IconTone.Blue, "Catalogue details",
                "Starting price, materials, dimensions, availability and whether you can design it in Studio."),
            Change(Icons.Rounded.SystemUpdate, IconTone.Cyan, "Shape-shifting update check",
                "While checking for updates, 35 expressive shapes morph into one another in a random order."),
            Change(Icons.Rounded.BugReport, IconTone.Red, "Diagnostics choices",
                "Choose what goes in a report and review it first. Nothing is sent automatically."),
        ),
    ),
    ChangeSection(
        "Changed",
        listOf(
            Change(Icons.Rounded.Dashboard, IconTone.Teal, "Home",
                "Creative Studio and the catalogue come first."),
            Change(Icons.Rounded.ConfirmationNumber, IconTone.Peach, "Clearer registration",
                "Errors say exactly what's wrong. Verified registration is still under development."),
            Change(Icons.Rounded.TouchApp, IconTone.Blue, "Easier tabs",
                "Bigger touch targets on the floating pill, and a bold label for the selected classic tab."),
        ),
    ),
    ChangeSection(
        "Fixed",
        listOf(
            Change(Icons.Rounded.Keyboard, IconTone.Peach, "Typing registration codes",
                "Typing a code quickly no longer drops characters."),
            Change(Icons.Rounded.SwipeLeft, IconTone.Blue, "Double-tapping back",
                "A quick double tap on a back arrow no longer goes back two screens."),
        ),
    ),
)

private val Changes015 = listOf(
    ChangeSection(
        "Added",
        listOf(
            Change(Icons.Rounded.SystemUpdate, IconTone.Cyan, "Check for updates",
                "Profile › Updates shows the version you have and the latest one, with a squiggle that wiggles while it checks. Download a new version in one tap."),
            Change(Icons.Rounded.NewReleases, IconTone.Green, "Updates section",
                "Check for updates and What's new now live together in Profile › Updates."),
        ),
    ),
    ChangeSection(
        "Changed",
        listOf(
            Change(Icons.Rounded.Lock, IconTone.Teal, "Internet, for updates only",
                "The app only goes online to ask GitHub for the latest version when you check. Nothing about you is sent."),
        ),
    ),
    ChangeSection(
        "Fixed",
        listOf(
            Change(Icons.Rounded.SwipeLeft, IconTone.Blue, "Going to Home",
                "Going from Profile or any tab to Home always shows Home now, never the previous tab or a blank screen."),
            Change(Icons.Rounded.Palette, IconTone.Purple, "Tabs after Design yours",
                "Tapping a tab after Design yours shows the tab, not the product page you'd left."),
            Change(Icons.Rounded.ColorLens, IconTone.Lavender, "Colour theme names",
                "\"Woodimension\" fits under its swatch."),
        ),
    ),
)

private val Changes014 = listOf(
    ChangeSection(
        "Added",
        listOf(
            Change(Icons.Rounded.Speed, IconTone.Green, "Performance setting",
                "Profile › Settings › Performance: High quality with every effect, or Performance for a snappier, lighter feel. Switches straight away."),
        ),
    ),
    ChangeSection(
        "Changed",
        listOf(
            Change(Icons.Rounded.SwipeLeft, IconTone.Teal, "Smoother screen changes",
                "Wood-grain artwork is drawn once and reused, Studio opens in two lighter steps, and the app's code is prepared ahead of time, so switching screens holds a steady 60 fps."),
            Change(Icons.Rounded.Bolt, IconTone.Peach, "A much smaller app",
                "Optimised to 1.9 MB instead of 13.9 MB."),
            Change(Icons.Rounded.AutoAwesome, IconTone.Purple, "Playful icon shapes",
                "Settings icons sit on cookies, clovers, flowers, gems and more. The Profile initial is a slanted pill."),
            Change(Icons.Rounded.Visibility, IconTone.Lavender, "Resting animations",
                "The turning logo and shapes pause after 10 seconds without a touch, saving battery."),
        ),
    ),
    ChangeSection(
        "Fixed",
        listOf(
            Change(Icons.Rounded.SwipeLeft, IconTone.Blue, "Going back to Home",
                "Tapping Home now slides it in like every other tab, instead of it jumping into view."),
            Change(Icons.Rounded.Edit, IconTone.Green, "\"Unsaved\" for no reason",
                "Tapping an option that's already selected in Studio no longer marks the design unsaved."),
            Change(Icons.Rounded.CollectionsBookmark, IconTone.Lavender, "Collection filter chips",
                "They scroll right to the screen edges instead of being cut off."),
            Change(Icons.Rounded.Delete, IconTone.Red, "Removing a product",
                "Going back during removal can't close two screens, and the removal always completes."),
            Change(Icons.Rounded.Palette, IconTone.Pink, "Dragging text in Studio",
                "Smoother: the title bar and the wood grain no longer redraw on every frame."),
        ),
    ),
)

private val Changes013 = listOf(
    ChangeSection(
        "Added",
        listOf(
            Change(Icons.Rounded.ColorLens, IconTone.Purple, "Colour themes",
                "Appearance › Colour theme: Woodimension, Wallpaper (Material You), six ready-made themes, or Custom with your own main and accent colours. Text stays readable whatever you pick."),
            Change(Icons.Rounded.Tune, IconTone.Blue, "Bar style: Classic or Pill",
                "Appearance › Navigation bar › Bar style. Classic is the full-width bar with names under the icons; the bubble behind the selected icon slides to the tab you tap with a springy stretch. Switches straight away."),
            Change(Icons.Rounded.Title, IconTone.Teal, "Title bar",
                "The five tabs share a title bar that stays still while the page slides underneath. Titles and each tab's own buttons crossfade, and Home greets you before changing to the app name."),
            Change(Icons.AutoMirrored.Rounded.Label, IconTone.Lavender, "Show tab labels",
                "Turn off for icons only: the names fade away and the bar smoothly gets shorter (Classic) or the capsule holds just the icon (Pill). Screen readers still hear every tab's name."),
        ),
    ),
    ChangeSection(
        "Changed",
        listOf(
            Change(Icons.Rounded.CallToAction, IconTone.Blue, "Classic bar is the default again",
                "The floating pill is still there as an optional style."),
            Change(Icons.Rounded.CallToAction, IconTone.Cyan, "Pill navigation bar",
                "The selected tab gets a capsule with its name. When you switch, the old capsule squashes away where it is, the new one grows out of the icon with a little bounce, and the bar springs to its new width."),
            Change(Icons.Rounded.SwipeLeft, IconTone.Teal, "Screen transitions",
                "Switching tabs slides the new page in from the side of the tab you tapped while the old one drifts away and fades, settling with a slight bounce. Reduce motion, or the system's Remove animations setting, uses a plain crossfade."),
            Change(Icons.Rounded.Visibility, IconTone.Green, "Faster scroll fade-ins",
                "On Home and in Creative Studio, content fades in over half a second as it scrolls into view, with no pause before it starts."),
            Change(Icons.Rounded.AutoAwesome, IconTone.Peach, "Highlight strength for every theme",
                "Highlight strength and accent-tinted cards now work with every colour theme except Woodimension's own, as well as with pure black."),
        ),
    ),
    ChangeSection(
        "Fixed",
        listOf(
            Change(Icons.Rounded.ScreenRotation, IconTone.Cyan, "Switching bar style or turning the phone",
                "No longer rebuilds the screens, so the page you're on, its scroll position and anything you've typed are kept."),
            Change(Icons.Rounded.Palette, IconTone.Purple, "Creative Studio held sideways",
                "On smaller phones the preview and controls now sit side by side, so the controls are never squeezed out of view."),
        ),
    ),
)

private val Changes012 = listOf(
    ChangeSection(
        "Added",
        listOf(
            Change(Icons.Rounded.CallToAction, IconTone.Blue, "Floating navigation pill",
                "A rounded bar that floats above the screen with your content visible around it. The bubble behind the selected tab flows to the next one like a liquid and settles with a little bounce."),
            Change(Icons.Rounded.Tune, IconTone.Periwinkle, "Navigation bar settings",
                "Appearance › Navigation bar: turn the floating pill on or off, show or hide labels, and choose where the bar sits in landscape."),
            Change(Icons.AutoMirrored.Rounded.Label, IconTone.Lavender, "Icons-only bar",
                "Hide the names under the icons for a slimmer bar with a bolder selection bubble."),
            Change(Icons.Rounded.ScreenRotation, IconTone.Cyan, "Side bar in landscape",
                "Stand the bar upright next to the camera: on the left when you turn your phone left, on the right when you turn it right."),
            Change(Icons.Rounded.Palette, IconTone.Purple, "Appearance screen",
                "Theme, colours, layout, buttons, motion and text size together in Profile › Settings › Appearance."),
            Change(Icons.Rounded.DarkMode, IconTone.Periwinkle, "Pure black (OLED)",
                "True black backgrounds in dark theme to save battery on OLED screens."),
            Change(Icons.Rounded.AutoAwesome, IconTone.Peach, "Highlight strength",
                "With Material You or pure black, cards and the bar take on your accent colour. Choose from five strengths."),
            Change(Icons.Rounded.BorderStyle, IconTone.Cyan, "Button borders",
                "Outline cards, settings and the navigation bar, with five thicknesses on a dotted slider."),
            Change(Icons.Rounded.Restore, IconTone.Green, "Studio autosave",
                "Unsaved designs are kept automatically and restored when you come back, even after closing the app."),
            Change(Icons.Rounded.Save, IconTone.Blue, "Save, Discard or Keep editing",
                "Opening a different design or product while you have unsaved work now asks what to do with it."),
            Change(Icons.Rounded.Delete, IconTone.Red, "Confirm before deleting",
                "Deleting a design, or discarding unsaved changes, asks first."),
            Change(Icons.Rounded.BugReport, IconTone.Red, "Send diagnostics",
                "Email the developer a report about your phone and app settings. You see everything first, nothing personal is included, and you send it from your own email app."),
            Change(Icons.Rounded.NewReleases, IconTone.Green, "What's new",
                "This page, in Profile › About."),
            Change(Icons.Rounded.CollectionsBookmark, IconTone.Lavender, "A livelier empty shelf",
                "An empty collection shows a turning shape that twists through circles, cookies and clovers, a new one every couple of seconds."),
            Change(Icons.Rounded.Visibility, IconTone.Teal, "Content fades in as you scroll",
                "On Home and in Creative Studio, only what's on screen is built at first; the rest fades in as you reach it."),
        ),
    ),
    ChangeSection(
        "Changed",
        listOf(
            Change(Icons.Rounded.LightMode, IconTone.Peach, "New logo animation",
                "The logo is now an 8-leaf clover with a \"W\", turning once every 26 seconds."),
            Change(Icons.Rounded.AutoAwesome, IconTone.Purple, "Livelier icon shapes",
                "The shapes behind icons now turn and twist through circles, cookies and clovers, in a new random order each time you see them."),
            Change(Icons.Rounded.SwipeLeft, IconTone.Teal, "Screen transitions",
                "Screens slide with a light fade and settle with a gentle bounce. Tabs slide toward the one you tap."),
            Change(Icons.Rounded.Tune, IconTone.Lavender, "Settings redesigned",
                "Clear tiles with colourful icons, bigger titles and each setting's current value shown underneath."),
            Change(Icons.Rounded.Palette, IconTone.Purple, "Settings moved",
                "Theme, motion and accessibility settings moved from the Profile page to the Appearance screen."),
            Change(Icons.Rounded.Dashboard, IconTone.Green, "Floating headers",
                "The Home and Profile headers are now rounded cards that float below the status bar."),
            Change(Icons.Rounded.ColorLens, IconTone.Purple, "Accent-tinted cards",
                "With Material You or pure black on, cards and the navigation bar pick up your accent colour."),
            Change(Icons.Rounded.Tablet, IconTone.Blue, "Bars on phones and tablets",
                "Phones keep the bottom bar in landscape. The side rail is now only used on tablets and unfolded foldables."),
            Change(Icons.Rounded.TouchApp, IconTone.Cyan, "Explore spruce button",
                "Now forest green with cream text, so it's easy to read in every theme."),
            Change(Icons.Rounded.ConfirmationNumber, IconTone.Peach, "Registration example",
                "The example code shown on the Register screen now only shows the format."),
        ),
    ),
    ChangeSection(
        "Fixed",
        listOf(
            Change(Icons.Rounded.TouchApp, IconTone.Blue, "Settings highlight",
                "Tapping a setting now highlights the whole tile, not a square in the middle."),
            Change(Icons.Rounded.Vibration, IconTone.Pink, "Haptic feedback setting",
                "Turning haptics off now stops every vibration straight away, including badge pop-ups and \"Design saved\"."),
            Change(Icons.Rounded.DarkMode, IconTone.Periwinkle, "Theme flash on launch",
                "The app opens in your chosen theme and text size, without flashing the defaults first."),
            Change(Icons.Rounded.CollectionsBookmark, IconTone.Lavender, "Removing a product",
                "No more brief \"no longer in your collection\" message while the screen closes."),
            Change(Icons.Rounded.ConfirmationNumber, IconTone.Peach, "Entering codes",
                "Fixing a character in the middle of a code no longer jumps the cursor to the end."),
            Change(Icons.Rounded.Edit, IconTone.Green, "\"Unsaved\" label",
                "A design started from a product no longer says \"unsaved\" before you've changed anything."),
            Change(Icons.Rounded.Delete, IconTone.Red, "Deleted designs",
                "A design deleted from Profile can no longer come back when you save in Studio."),
            Change(Icons.Rounded.Save, IconTone.Blue, "Saving",
                "Changes made while a save is in progress are kept, and designs always get a name."),
            Change(Icons.Rounded.EmojiEvents, IconTone.Peach, "Curator badge",
                "Progress now goes down correctly when you remove products."),
            Change(Icons.Rounded.WbSunny, IconTone.Peach, "Home greeting",
                "\"Good morning\" changes to afternoon and evening while the app is open."),
            Change(Icons.Rounded.Keyboard, IconTone.Teal, "Keyboard in Studio",
                "Text fields stay above the keyboard while you type."),
            Change(Icons.Rounded.Favorite, IconTone.Red, "Favourite heart",
                "Quick taps on the heart always end up where you expect."),
            Change(Icons.AutoMirrored.Rounded.Label, IconTone.Lavender, "Cut-off labels",
                "Long tab names like \"Collection\" always fit in the bar."),
            Change(Icons.Rounded.Speed, IconTone.Teal, "Lag when switching screens",
                "Switching screens is smoother, and Creative Studio no longer pauses as it opens."),
            Change(Icons.Rounded.Edit, IconTone.Pink, "Dragging text in Studio",
                "Moving your text around the preview is much smoother."),
        ),
    ),
    ChangeSection(
        "Removed",
        listOf(
            Change(Icons.Rounded.RemoveCircle, IconTone.Red, "Morphing logo",
                "Replaced by the turning clover."),
            Change(Icons.Rounded.RemoveCircle, IconTone.Red, "Circle-to-cookie wobble",
                "The old back-and-forth morph behind icons, replaced by the new turning shapes."),
            Change(Icons.Rounded.RemoveCircle, IconTone.Red, "Settings on the Profile page",
                "Moved to the Appearance screen rather than removed."),
            Change(Icons.Rounded.RemoveCircle, IconTone.Red, "Arrows on settings rows",
                "For a cleaner look, in line with the new tiles."),
            Change(Icons.Rounded.RemoveCircle, IconTone.Red, "Squeezed side rail on phones",
                "Phones in landscape no longer switch to the tablet rail with the logo."),
            Change(Icons.Rounded.RemoveCircle, IconTone.Red, "Demo codes in public builds",
                "Demonstration registration codes are no longer included in release versions. Registration opens when secure online verification launches."),
        ),
    ),
    ChangeSection(
        "Behind the scenes",
        listOf(
            Change(Icons.Rounded.Storage, IconTone.Blue, "Safer updates",
                "Your collection, designs and badges are set up to carry over safely through future app updates."),
            Change(Icons.Rounded.Bolt, IconTone.Peach, "Faster start-up of screens",
                "The app's code is prepared ahead of time, fonts load in the background and artwork is reused instead of redrawn."),
            Change(Icons.Rounded.Science, IconTone.Green, "Testing build",
                "A separate demo build for testing, with sample registration codes, that installs alongside the app."),
            Change(Icons.Rounded.Verified, IconTone.Teal, "More checks",
                "New automatic tests make sure diagnostics reports never include personal details."),
        ),
    ),
)

@Composable
fun WhatsNewScreen(onBack: () -> Unit) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val context = LocalContext.current
    val version = remember(context) {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty()
    }

    val fade = rememberScreenFade()
    // Only the newest version at first; the rest on request, so the screen isn't one long list.
    var showAll by rememberSaveable { mutableStateOf(false) }
    val shown = if (showAll) Releases else Releases.take(1)

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            Box(Modifier.fadingTopBar(fade)) {
                LargeTopAppBar(
                    colors = fade.barColors(),
                    title = { Text("What's new", fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 8.dp)) },
                    navigationIcon = {
                        CircleBackButton(onBack)
                    },
                    scrollBehavior = scrollBehavior,
                )
            }
        },
    ) { padding ->
        // Lazy: a long list, so sections are only built as you scroll to them.
        LazyColumn(
            modifier = Modifier.fillMaxSize().fadingContent(fade),
            contentPadding = PaddingValues(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (version.isNotBlank()) {
                item(key = "version") {
                    Text(
                        "You have version $version",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .widthIn(max = 640.dp)
                            .fillMaxWidth()
                            .padding(start = 28.dp, end = 28.dp, top = 4.dp),
                    )
                }
            }
            shown.forEach { release ->
                item(key = "release-${release.version}") {
                    Text(
                        "Version ${release.version}",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .widthIn(max = 640.dp)
                            .fillMaxWidth()
                            .padding(start = 28.dp, end = 28.dp, top = 28.dp)
                            .semantics { heading() },
                    )
                }
                release.sections.forEach { section ->
                    item(key = "header-${release.version}-${section.title}") {
                        Column(Modifier.widthIn(max = 640.dp).fillMaxWidth()) { SettingsSectionHeader(section.title) }
                    }
                    item(key = "group-${release.version}-${section.title}") {
                        Column(Modifier.widthIn(max = 640.dp).fillMaxWidth()) {
                            SettingsGroup {
                                section.changes.forEach { change -> tile { ChangeTile(change) } }
                            }
                        }
                    }
                }
            }
            if (Releases.size > 1) {
                item(key = "show-all") {
                    FilledTonalButton(
                        onClick = { showAll = !showAll },
                        modifier = Modifier
                            .widthIn(max = 640.dp)
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 20.dp, top = 28.dp),
                    ) {
                        Text(if (showAll) "Show only the newest version" else "Show all versions and their features")
                    }
                }
            }
        }
    }
}

@Composable
private fun ChangeTile(change: Change) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = GroupPadding, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingIcon(change.icon, change.tone)
        Spacer(Modifier.width(18.dp))
        Column(Modifier.weight(1f)) {
            Text(change.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
            Text(change.detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
