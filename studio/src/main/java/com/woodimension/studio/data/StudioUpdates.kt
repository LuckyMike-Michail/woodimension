package com.woodimension.studio.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL

/** Where Studio's releases are published: the same GitHub repo as the customer app, under tags like `studio-v0.1.1`. */
object StudioUpdateConfig {
    const val OWNER = "LuckyMike-Michail"
    const val REPO = "woodimension"
    const val TAG_PREFIX = "studio-v"
    const val LIST_API = "https://api.github.com/repos/$OWNER/$REPO/releases?per_page=30"
    const val RELEASES_PAGE = "https://github.com/$OWNER/$REPO/releases"
}

/** Version numbers as people read them: "0.1.10" is newer than "0.1.9". */
object StudioVersion {
    /** "0.1.1-debug" gives "0.1.1"; "studio-v0.1.1" gives "0.1.1". */
    fun clean(name: String): String = name.trim().removePrefix(StudioUpdateConfig.TAG_PREFIX).removePrefix("v").removePrefix("V").substringBefore('-')

    fun compare(a: String, b: String): Int {
        val x = clean(a).split('.').map { it.toIntOrNull() ?: 0 }
        val y = clean(b).split('.').map { it.toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(x.size, y.size)) {
            val diff = x.getOrElse(i) { 0 } - y.getOrElse(i) { 0 }
            if (diff != 0) return diff
        }
        return 0
    }
}

data class StudioRelease(val version: String, val title: String, val publishedOn: String, val notes: String, val apkUrl: String?, val pageUrl: String)

sealed interface StudioUpdateResult {
    data class UpToDate(val version: String) : StudioUpdateResult
    data class Available(val release: StudioRelease) : StudioUpdateResult
    data class Failed(val message: String) : StudioUpdateResult
}

/**
 * Asks GitHub for Studio's newest release. It runs only when you open Check for updates and tap the button, and sends
 * nothing about you: a plain request for the public release list, like any browser would make. Only releases tagged
 * `studio-v…` count, so the customer app's releases are never mistaken for Studio's.
 */
class StudioUpdateChecker(private val fetch: suspend () -> String = { httpGet(StudioUpdateConfig.LIST_API) }) {
    suspend fun check(installedVersionName: String): StudioUpdateResult = try {
        val releases = parse(fetch())
        val newest = releases.firstOrNull()
        when {
            newest == null -> StudioUpdateResult.Failed("No Studio release has been published yet.")
            StudioVersion.compare(newest.version, installedVersionName) > 0 -> StudioUpdateResult.Available(newest)
            else -> StudioUpdateResult.UpToDate(StudioVersion.clean(installedVersionName))
        }
    } catch (e: Exception) {
        StudioUpdateResult.Failed("Couldn't reach GitHub. Check the connection and try again.")
    }

    companion object {
        /** Studio's releases from GitHub's list, newest first. Drafts and everything not tagged `studio-v…` are ignored. */
        fun parse(json: String): List<StudioRelease> {
            val array = JSONArray(json)
            return (0 until array.length()).map { array.getJSONObject(it) }
                .filter { !it.optBoolean("draft", false) && it.optString("tag_name").startsWith(StudioUpdateConfig.TAG_PREFIX) }
                .sortedWith { a, b -> StudioVersion.compare(b.optString("tag_name"), a.optString("tag_name")) }
                .map { o ->
                    val version = StudioVersion.clean(o.optString("tag_name"))
                    StudioRelease(
                        version = version,
                        title = o.optString("name").ifBlank { "Woodimension Studio $version" },
                        publishedOn = o.optString("published_at").take(10),
                        notes = tidy(o.optString("body")),
                        apkUrl = apkUrl(o.optJSONArray("assets")),
                        pageUrl = o.optString("html_url").takeIf(::isTrustedGitHubUrl) ?: StudioUpdateConfig.RELEASES_PAGE,
                    )
                }
        }

        internal fun apkUrl(assets: JSONArray?): String? {
            if (assets == null) return null
            for (i in 0 until assets.length()) {
                val asset = assets.getJSONObject(i)
                if (asset.optString("name").endsWith(".apk")) return asset.optString("browser_download_url").takeIf(::isTrustedGitHubUrl)
            }
            return null
        }

        /** Release notes are Markdown; this keeps them readable as plain text. */
        internal fun tidy(body: String): String = body.lineSequence()
            .map { it.trim().removePrefix("#").removePrefix("#").removePrefix("#").trim().replace("**", "").replace("`", "") }
            .filter { it.isNotEmpty() && !it.startsWith("```") }
            .joinToString("\n")
            .take(2000)

        /** Only follow links that stay on GitHub; the API response is external input. */
        internal fun isTrustedGitHubUrl(value: String): Boolean = runCatching {
            val url = URL(value)
            url.protocol == "https" && (url.host == "github.com" || url.host.endsWith(".github.com") || url.host.endsWith(".githubusercontent.com"))
        }.getOrDefault(false)
    }
}

internal suspend fun httpGet(url: String): String = withContext(Dispatchers.IO) {
    val connection = URL(url).openConnection() as HttpURLConnection
    try {
        connection.connectTimeout = 10_000
        connection.readTimeout = 10_000
        connection.setRequestProperty("Accept", "application/vnd.github+json")
        check(connection.responseCode == 200) { "GitHub answered ${connection.responseCode}" }
        connection.inputStream.bufferedReader().use { it.readText() }
    } finally {
        connection.disconnect()
    }
}

/** What changed in each Studio version, newest first. Add the next version at the top when it's released. */
data class StudioChange(val title: String, val detail: String)
data class StudioReleaseNotes(val version: String, val date: String, val summary: String, val changes: List<StudioChange>)

val StudioReleaseHistory = listOf(
    StudioReleaseNotes(
        "0.10.0", "2026-12-10", "Baskets with several pieces, the multi-piece discount and ready times.",
        listOf(
            StudioChange("Baskets", "A request can have several pieces (up to 10 designs, 1–20 of each). Each piece is listed with its own engraving files, numbered, and its own photo check."),
            StudioChange("Discount reminder", "When you approve a request with 3 or more pieces, Studio shows the discount the customer was shown (10%, 15% or 20%), so you can take it off the price."),
            StudioChange("Ready times", "Studio shows how long the customer was told it would usually take. Wall art and desk organisers usually take 3–5 days and can be ready separately: say which pieces are ready in your message."),
        ),
    ),
    StudioReleaseNotes(
        "0.9.0", "2026-12-10", "8 more products in the laser files, and customers' own photos.",
        listOf(
            StudioChange("8 more products", "Name stands, gaming decor, layered wall art, ornaments, phone stands, mini signs, photo frames and desk organisers. Their SVG has every piece to cut on one sheet: bases with slots, the phone stand's kickstand, wall art layers, a frame's back and easel, the organiser's box panels."),
            StudioChange("Customer photos", "A design can have the customer's own photo. It never comes through the app: the customer emails it, already cropped to the shape of the green box in the engraving file."),
            StudioChange("Check before approving", "Approve stays off until you tick that you've checked the customer's photo: the phone only blocks nudity automatically. Decline it if it isn't suitable."),
            StudioChange("Delete when done", "Once a photo order ends, Studio reminds you to delete the photo from the orders mailbox and anywhere it was copied."),
        ),
    ),
    StudioReleaseNotes(
        "0.8.2", "2026-12-08", "Dark mode fix.",
        listOf(
            StudioChange("Readable in dark mode", "Icons and text that aren't on a card or panel follow the theme's colour, so none of them stay black on a dark background."),
        ),
    ),
    StudioReleaseNotes(
        "0.8.1", "2026-12-07", "The back of a keychain is now its own laser file.",
        listOf(
            StudioChange("Separate back file", "Keychain orders have a Front laser file and a Back laser file. The front has the cut line and front engraving; the back has only the back engraving."),
            StudioChange("Green guide outline", "The back file shows the piece turned over in green, with the hole on the other side, to line it up. Switch the green layer's output off in LightBurn: it isn't cut."),
        ),
    ),
    StudioReleaseNotes(
        "0.8.0", "2026-12-06", "Keychain engraving files at their real sizes, with the back on its own blue layer.",
        listOf(
            StudioChange("Real keychain sizes", "Small 61 × 34 mm, Medium 82.5 × 46 mm and Large 104 × 58 mm, with the right corners and the 7.74 mm hole on every shape."),
            StudioChange("The back of the keychain", "A blue layer for the back: the logo badge, or the customer's personalised back. Flip the piece left to right, then engrave it. The job sheet describes it."),
            StudioChange("Checked for LightBurn", "Every shape and size: real millimetres, all corners rounded, stroke-only cut lines, text as paths."),
        ),
    ),
    StudioReleaseNotes(
        "0.7.2", "2026-12-05", "Engraving files use the same fixed fonts as the customer app 0.14.1 and the website.",
        listOf(
            StudioChange("Fixed engraving fonts", "The SVG and the PDF job sheet draw text with the bundled engraving fonts and the same line breaks the customer sees, instead of this phone's own fonts."),
        ),
    ),
    StudioReleaseNotes(
        "0.7.1", "2026-12-05", "Engraving files use only whole stars and dots, matching the customer app 0.13.2.",
        listOf(
            StudioChange("Whole stars and dots", "Star and dot patterns are placed only where they fit whole on the piece, never cut off by the edge or over the hole, exactly as the customer now sees them."),
        ),
    ),
    StudioReleaseNotes(
        "0.7.0", "2026-12-05", "Engraving files for approved orders: an SVG for LightBurn and a PDF job sheet.",
        listOf(
            StudioChange("Engraving files", "On an order's page, from Approved on (never before), Engraving files shows the piece as the laser sees it, at its real size."),
            StudioChange("Laser file (SVG)", "Real size in millimetres, ready for LightBurn: red is the cut line (outline and hole), black is engraved. The text is already shapes, so no font is needed, and it breaks over lines exactly as the customer designed it."),
            StudioChange("Job sheet (PDF)", "One A4 page with the order reference, the drawing at real size, shape, wood, size, text, font, depth, pattern and the customer's instructions."),
            StudioChange("Share or save", "Share either file (Quick Share, Drive, email) to get it to your computer, or save it to the phone."),
        ),
    ),
    StudioReleaseNotes(
        "0.6.1", "2026-12-04", "Find a piece by its serial, see every gift code, and pick serials for NFC tags.",
        listOf(
            StudioChange("Find a piece", "Passport & codes > Find a piece: type a serial (\"2026 bk 1\" works too) or tap one of the latest codes to see the product, wood, when its code was made, its batch, whether it's registered (a guest tag, never a name) and its gift history. Write NFC tag starts with that serial."),
            StudioChange("Gifts", "Passport & codes > Gifts lists every gift code with its piece, guest tags and dates, filtered by Waiting, Received, Cancelled or Expired."),
            StudioChange("Pick a serial for a tag", "Write NFC tag has Choose from recent codes, unregistered ones first, so you don't have to type the serial."),
        ),
    ),
    StudioReleaseNotes(
        "0.6.0", "2026-12-04", "Back that stays in Studio, a customisable Overview, and the customer app's appearance options.",
        listOf(
            StudioChange("Back stays in Studio", "Back goes to the screen before instead of closing Studio (which asked for your fingerprint again). On the Overview, Back once shows \"Press back again to close Studio\". Every screen has a round back button beside its title."),
            StudioChange("Customise your Overview", "Tap Customise overview (the pen) under the backend banner: the widgets zoom out with a border in your theme's colour, and you can move them up or down or remove them. The + at the end adds widgets, each shown with a little picture: Orders, Handovers, Quick actions, Analytics and Cloud monitor."),
            StudioChange("More appearance options", "Colour themes (Woodimension, Wallpaper, Forest, Ocean, Lavender, Rose, Honey, Slate and your own Custom colours), highlight strength, when the pill shows tab names, button borders, haptic feedback and high contrast. Dynamic colours is now the Wallpaper theme."),
            StudioChange("Fixed", "Text size and page transitions are a 2x2 grid, so Larger is no longer squeezed letter by letter."),
        ),
    ),
    StudioReleaseNotes(
        "0.5.0", "2026-12-04", "Handovers: scan the pickup code and check the piece with the customer.",
        listOf(
            StudioChange("Handovers", "A new Handovers screen lists orders waiting for pickup, posted orders and recent pickups. Scan the customer's pickup code (on their phone or watch), check the product and engraving with them, tick that they confirmed it, then hand it over. The server checks the code and that it's handed over only once."),
            StudioChange("Safer pickups", "Orders that are ready to collect get a one-time pickup code only the customer's app can read. An order collected in person can now only be marked collected in Handovers. Posted orders work as before."),
            StudioChange("No camera permission", "Scanning uses Google's code scanner, which runs inside Google Play services: Studio never gets the camera or a picture, only the code's text."),
        ),
    ),
    StudioReleaseNotes(
        "0.4.2", "2026-12-04", "Serial numbers for new certificate codes.",
        listOf(
            StudioChange("Serial numbers", "Passport & codes now shows each new code with its public serial number (like WDS-2026-BK-00001), and Share or copy includes both. Print the private code and the public serial on the certificate: the serial goes on the passport and the NFC tag."),
        ),
    ),
    StudioReleaseNotes(
        "0.4.1", "2026-12-03", "The back gesture shows where you're going.",
        listOf(
            StudioChange("Predictive back", "On Android 14 and newer, swiping back shows a preview of the screen you're going back to. Unsaved-changes checks still ask before anything is lost."),
        ),
    ),
    StudioReleaseNotes(
        "0.4.0", "2026-12-03", "Write NFC passport tags for finished pieces.",
        listOf(
            StudioChange("Passport tags", "Each order has a Passport tag section: type the serial number from the piece's certificate and hold a blank NFC tag to the phone. The tag gets only the public serial, as a link that opens the piece's passport in the Woodimension app. You can lock the tag so it can't be changed."),
        ),
    ),
    StudioReleaseNotes(
        "0.3.0", "2026-12-03", "Analytics, Security, feature requests and an optional fingerprint lock.",
        listOf(
            StudioChange("Fingerprint lock", "Optional: Settings > App lock. After you've signed in, Studio asks for your fingerprint every time you open it or come back to it. Your fingerprint never leaves the phone."),
            StudioChange("Feature requests", "Ideas customers send with the new Request a feature button now have their own screen, with reply and close, separate from Support."),
            StudioChange("Analytics", "Trends from Woodimension's own orders: requests and finished orders per week and month, how long orders take, and the most-requested products. Nothing tracks customers."),
            StudioChange("Security", "Who has staff access, whether this phone passes App Check, and the latest staff actions. Staff-only actions can now require App Check."),
            StudioChange("Faster lists", "Orders and Support load 50 at a time with Show older, and anything waiting for you always shows."),
            StudioChange("Easier to read", "Screen titles work as headings for TalkBack, the menu reads each tab once, the sign-in heading is readable in the dark theme, and long words in the banner no longer break with large text."),
        ),
    ),
    StudioReleaseNotes(
        "0.2.0", "2026-12-02", "Support, Remote config, Labs, Releases and a Cloud monitor, all without collecting customer data.",
        listOf(
            StudioChange("A new icon", "Studio has a new icon: the wooden W with a pencil and copper guide lines on charcoal, with a matching silhouette for Android's themed icons."),
            StudioChange("No customer data", "Woodimension collects nothing from customers, and Studio is built to match: diagnostics and feedback are not collected, support shows only what a customer chose to write, and the Cloud monitor shows business totals, never what customers do."),
            StudioChange("Support", "An inbox of conversations with a reply box and close or reopen. A reply sends the customer a short notification that never contains your words."),
            StudioChange("Remote config", "Switches for maintenance mode, a notice and a minimum version, shown as cards on Home in the customer app."),
            StudioChange("Labs", "Write and publish the Labs projects the customer app shows."),
            StudioChange("Releases", "See what's published on GitHub for both apps, and publish a \"new version is out\" notice."),
            StudioChange("Cloud monitor", "Daily totals for orders, open conversations, products and codes, with links to Firebase usage and billing."),
        ),
    ),
    StudioReleaseNotes(
        "0.1.6", "2026-12-01", "The jelly pill no longer freezes halfway.",
        listOf(
            StudioChange("Pill fix", "Found by recording the screen on a real phone: the capsule shot across, froze for about a third of a second while the tab's name opened, then carried on. It now chases its tab smoothly, crossing in about a tenth of a second, overshooting and wobbling into place within about 0.3 seconds."),
        ),
    ),
    StudioReleaseNotes(
        "0.1.5", "2026-12-01", "A jelly navigation pill, and pull down to reload the Overview.",
        listOf(
            StudioChange("Jelly pill", "One capsule now springs from tab to tab, thinning as it moves fast and overshooting a little. Tabs squish when pressed, spring back, and the icon pops when you pick it. Same numbers as the Woodimension app's Jelly pill, tuned by Animation strength."),
            StudioChange("Pull to reload", "Pull the Overview down to reload it. The page stays on screen while it updates. The Refresh button is gone."),
        ),
    ),
    StudioReleaseNotes(
        "0.1.4", "2026-12-01", "Slide or Fade, animation strength, and a navigation pill that fits.",
        listOf(
            StudioChange("Slide or Fade", "Settings › Appearance › Motion: choose how screens change. Fade is a plain cross-fade; Slide is the Woodimension app's slide."),
            StudioChange("Animation strength", "A Softer to Rougher slider for how springy Studio's animations are, like in the Woodimension app."),
            StudioChange("A pill that fits", "The navigation pill is tighter and keeps clear of the screen's edges."),
            StudioChange("Names melt away", "When you open a screen its name shows in the pill for a moment, then fades and shrinks away with a jelly-like wobble, leaving more room."),
        ),
    ),
    StudioReleaseNotes(
        "0.1.3", "2026-12-01", "A plain fade between screens, bold text and a new shape every visit.",
        listOf(
            StudioChange("Fade between screens", "Screens now cross-fade with no movement, the same as the Woodimension app's Fade page transition, and settle in a fraction of a second. This replaces the slow slide of 0.1.2."),
            StudioChange("Bold text", "Settings › Appearance › Bold text steps every text weight up for a heavier look."),
            StudioChange("A new shape every visit", "The spinning W mark on the Overview and Check for updates screens takes a different shape each time the screen opens, at the same speed."),
        ),
    ),
    StudioReleaseNotes(
        "0.1.2", "2026-12-01", "Soft slide-and-fade between screens, and a better update screen.",
        listOf(
            StudioChange("Gentle screen changes", "Moving between tabs, settings pages and lists slides a short way and fades, unhurried rather than snappy. Reduce motion turns it into a short fade."),
            StudioChange("Update screen", "Check for updates now looks like the Woodimension app's: the spinning mark, your version in big numbers, a wavy line and a shape that keeps morphing while it checks."),
        ),
    ),
    StudioReleaseNotes(
        "0.1.1", "2026-12-01", "A new look, Settings and in-app updates.",
        listOf(
            StudioChange("New look", "Studio now looks like the customer app: wood-grain banner, organic badges, colour tiles and a floating navigation pill."),
            StudioChange("Settings", "Appearance (theme, colours, pure black, text size, font, motion), Performance, Check for updates and What's new."),
            StudioChange("Check for updates", "Studio looks for new versions of itself on GitHub and links you to the download."),
            StudioChange("News, Polls and Passport & codes", "Write news posts, run polls and make certificate codes."),
        ),
    ),
    StudioReleaseNotes(
        "0.1.0", "2026-11-30", "The first Studio.",
        listOf(
            StudioChange("Orders", "See requests, approve them with a price and move them through production."),
            StudioChange("Products", "Add, edit, publish and archive products."),
        ),
    ),
)
