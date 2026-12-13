package com.woodimension.shared.watch

import org.json.JSONArray
import org.json.JSONObject

/*
 * Woodimension for Wear OS: what the phone sends to a paired watch, and how they pair.
 *
 * The copy goes straight from the phone to the watch over Wear OS's own phone–watch link (the
 * Wearable Data Layer), never through Woodimension's servers. It's read-only and holds no private
 * registration codes, no contact details and nothing typed into a request beyond the product name.
 */

/** Paths and names both apps use on the Wear OS link. */
object WatchLink {
    /** Declared by the watch app (res/values/wear.xml), so the phone can find watches that have it. */
    const val CAPABILITY_WATCH = "woodimension_watch"

    /** Phone → watch request: the pairing code typed on the phone. Answer: a [PairAnswer] name. */
    const val PATH_PAIR = "/woodimension/pair"
    /** Phone → watch message: a [WatchSnapshot]. Only accepted from the paired phone. */
    const val PATH_SNAPSHOT = "/woodimension/snapshot"
    /** Phone → watch message: forget the phone and wipe the copy. Only accepted from the paired phone. */
    const val PATH_UNPAIR = "/woodimension/unpair"
    /** Watch → phone message: please send a fresh copy. Only answered for the paired watch. */
    const val PATH_SYNC_REQUEST = "/woodimension/sync"

    const val CODE_LENGTH = 6

    /** Keeps only digits, at most [CODE_LENGTH] of them (for the phone's code field). */
    fun cleanCode(typed: String): String = typed.filter { it.isDigit() }.take(CODE_LENGTH)

    fun isCodeShaped(code: String): Boolean = code.length == CODE_LENGTH && code.all { it.isDigit() }

    /** "123456" → "123 456", easier to read on a small screen. */
    fun spaced(code: String): String = if (code.length == CODE_LENGTH) code.take(3) + " " + code.drop(3) else code

    /**
     * Links the watch opens on the phone ("Open on phone"): woodimension://open/product/<id> and
     * woodimension://open/design/<id>. The phone app opens that Shop product or design; nothing else is in them.
     */
    const val OPEN_SCHEME = "woodimension"
    const val OPEN_HOST = "open"
    fun productLink(productId: String): String = "$OPEN_SCHEME://$OPEN_HOST/product/$productId"
    fun designLink(designId: Long): String = "$OPEN_SCHEME://$OPEN_HOST/design/$designId"

    private val productIdShape = Regex("[A-Za-z0-9_-]{1,64}")

    /** What a link from [productLink] or [designLink] asks for; null for anything else (checked strictly). */
    fun parseOpen(link: String?): OpenOnPhone? {
        val rest = link?.removePrefix("$OPEN_SCHEME://$OPEN_HOST/")?.takeIf { it != link } ?: return null
        val parts = rest.split("/")
        if (parts.size != 2) return null
        return when (parts[0]) {
            "product" -> parts[1].takeIf { productIdShape.matches(it) }?.let { OpenOnPhone.Product(it) }
            "design" -> parts[1].toLongOrNull()?.takeIf { it > 0 }?.let { OpenOnPhone.Design(it) }
            else -> null
        }
    }
}

/** Something the watch asked the phone to open. */
sealed interface OpenOnPhone {
    data class Product(val id: String) : OpenOnPhone
    data class Design(val id: Long) : OpenOnPhone
}

/** The watch's answer to a pairing attempt. */
enum class PairAnswer {
    /** Paired: the phone may now send copies. */
    Ok,
    /** Not the code on the watch's screen. */
    Wrong,
    /** Too many wrong tries or the code is too old: the watch shows a new one. */
    NewCode,
    /** The watch is already paired with another phone. Unpair it there (or on the watch) first. */
    Taken;

    companion object {
        fun from(bytes: ByteArray?): PairAnswer? = bytes?.let { b -> entries.firstOrNull { it.name == String(b, Charsets.UTF_8) } }
    }
}

/** The watch's rules for a pairing attempt. Pure, so it's tested on the computer. */
object PairingRules {
    /** A code shown on the watch is good for this long. */
    const val CODE_LIFETIME_MILLIS = 10 * 60 * 1000L
    /** Wrong tries allowed before the watch makes a new code. */
    const val MAX_WRONG = 5

    data class Decision(val answer: PairAnswer, val wrongTries: Int)

    fun check(entered: String, shown: String?, shownAt: Long, wrongTries: Int, alreadyPairedWith: String?, from: String, now: Long): Decision {
        if (alreadyPairedWith != null && alreadyPairedWith != from) return Decision(PairAnswer.Taken, wrongTries)
        if (shown == null || now - shownAt > CODE_LIFETIME_MILLIS || now < shownAt) return Decision(PairAnswer.NewCode, 0)
        if (WatchLink.isCodeShaped(entered) && constantTimeEquals(entered, shown)) return Decision(PairAnswer.Ok, 0)
        val tries = wrongTries + 1
        return if (tries >= MAX_WRONG) Decision(PairAnswer.NewCode, 0) else Decision(PairAnswer.Wrong, tries)
    }

    /** A fresh code from [random] (the watch passes SecureRandom). */
    fun newCode(random: java.util.Random): String = (1..WatchLink.CODE_LENGTH).joinToString("") { random.nextInt(10).toString() }

    private fun constantTimeEquals(a: String, b: String): Boolean {
        if (a.length != b.length) return false
        var diff = 0
        for (i in a.indices) diff = diff or (a[i].code xor b[i].code)
        return diff == 0
    }
}

/** How an order looks on the watch. */
enum class WatchOrderGroup(val label: String) {
    Waiting("Waiting for approval"),
    Active("In the workshop"),
    Ready("Ready to collect"),
    Done("Collected"),
    Closed("Cancelled or declined"),
}

data class WatchOrder(
    val reference: String,
    val name: String,
    /** The stage's or issue's own words, e.g. "Laser engraving or cutting". */
    val status: String,
    /** 1-based stage number out of [steps]. */
    val step: Int,
    val steps: Int,
    val group: WatchOrderGroup,
    /** The latest message from Woodimension, if any (short). */
    val message: String = "",
    /** What the pickup QR code holds (the order reference only), when it's ready to collect. */
    val pickupCode: String? = null,
    val updatedAt: Long = 0,
    /** The order's history, oldest first (at most [WatchSnapshot.MAX_EVENTS]). */
    val timeline: List<WatchEvent> = emptyList(),
    /** The design, in the customer app's design JSON (DesignWire), so the watch can draw a small preview. */
    val design: String? = null,
)

/** One step in an order's history: what happened ([label]), when, and any short message from Woodimension. */
data class WatchEvent(val label: String, val at: Long, val message: String = "")

data class WatchPiece(
    val name: String,
    /** The kind of product, e.g. "Bookmark". */
    val kind: String,
    val wood: String,
    /** Public serial, e.g. "WDS-2026-BK-00001" (empty for older pieces). Never the private code. */
    val serial: String = "",
    /** "2026-11-30" or empty. */
    val made: String = "",
    val registeredAt: Long = 0,
    val personalisation: String = "",
    val favourite: Boolean = false,
    val sample: Boolean = false,
)

data class WatchNews(val title: String, val tag: String, val summary: String)

/** Whether a product can be ordered now, is on its way, or isn't being made (the phone Shop's availability filter). */
enum class WatchProductGroup(val label: String) {
    AvailableNow("Available now"),
    ComingSoon("Coming soon"),
    NotMadeNow("Sold out or paused"),
}

/** A product in the phone's Shop, for browsing on the watch. Ordering stays on the phone. */
data class WatchProduct(
    val id: String,
    val name: String,
    /** The category id (ProductCategory.id), e.g. "keychain". */
    val category: String,
    val tagline: String = "",
    /** "€5 – €13" or Woodimension's own price. */
    val price: String = "",
    /** The starting price in whole euro, for the price filter and sorting. */
    val startingPrice: Int = 0,
    /** Wood display names, e.g. "Birch". */
    val woods: List<String> = emptyList(),
    /** "Birch (spruce coming soon)". */
    val materials: String = "",
    /** "Made to order", "Coming soon", … */
    val availability: String = "",
    val group: WatchProductGroup = WatchProductGroup.AvailableNow,
    val featured: Boolean = false,
    val dimensions: String = "",
)

/** One of the person's Creative Studio designs (newest first), for Home's "Your designs". */
data class WatchDesign(
    val name: String,
    /** ProductCategory.id. */
    val category: String,
    val updatedAt: Long = 0,
    val complete: Boolean = false,
    /** The design in DesignWire JSON, for the preview (null when too big). */
    val design: String? = null,
    /** The design's number on the phone (0 from older phones), for "Resume on phone". */
    val id: Long = 0,
)

/** A badge the person has earned. [shape] and [tone] are the phone's BadgeShape and BadgeTone names. */
data class WatchBadge(val title: String, val description: String, val shape: String, val tone: String, val unlockedAt: Long = 0)

/**
 * The phone's appearance choices, for a watch set to "Match my phone". [theme] is a theme name: Woodimension, Forest,
 * Ocean, Lavender, Rose, Honey, Slate, Custom (with [customMain] and [customAccent]) or WatchFace (the phone's
 * Wallpaper colours become the watch face's). The watch ignores names it doesn't know.
 */
data class WatchAppearance(
    val theme: String = "Woodimension",
    val customMain: Int = 0,
    val customAccent: Int = 0,
    /** 1.0, 1.15 or 1.3. */
    val textScale: Float = 1f,
    val bold: Boolean = false,
    val highContrast: Boolean = false,
    val reduceMotion: Boolean = false,
    val haptics: Boolean = true,
    /**
     * How lively the phone's animations are, from 0 (softest) to 11 (roughest); 5 is the usual feel. The watch scales
     * its own springs by it, gentler than the phone's.
     */
    val animationStrength: Int = 5,
    /** The phone's navigation bar style (Calm, Bouncy, Jelly, Liquid, Hop, Magnet): the watch's ring moves the same way. */
    val motionStyle: String = "Jelly",
    /** The phone's page transition (Slide, Fade, Zoom, CardSwipe, DepthStack, Expand, Living), for the watch's tab changes. */
    val pageTransition: String = "Slide",
    /** The phone's app font (Rounded, Flex, System, Serif). */
    val font: String = "Rounded",
    /** Outlines around buttons and cards, and their thickness step (0..4). */
    val borders: Boolean = false,
    val borderLevel: Int = 1,
    /** How strongly cards are tinted with the theme's colour, 0 (subtle) to 4 (strong). */
    val highlight: Int = 2,
    /** HighQuality, Default (Balanced) or Performance. */
    val performance: String = "Default",
    /**
     * Whether the phone is showing dark mode right now (its own setting, or the system's when it follows the system).
     * Null when the phone didn't say (phone apps before 1.6.2): the watch then keeps its own Light mode setting.
     */
    val dark: Boolean? = null,
)

/** Everything the watch shows, as the phone saw it at [sentAt]. */
data class WatchSnapshot(
    val sentAt: Long,
    val orders: List<WatchOrder> = emptyList(),
    val pieces: List<WatchPiece> = emptyList(),
    val news: List<WatchNews> = emptyList(),
    /** Short notices: a new app version, a pause to online features, a note from Woodimension. */
    val updates: List<String> = emptyList(),
    /** Sent by the demo app: everything in it is sample data. */
    val demo: Boolean = false,
    /** The phone's appearance (for "Match my phone"); null from phones that don't send it. */
    val appearance: WatchAppearance? = null,
    /** The Shop's products (empty from phones before app 1.5.0). */
    val products: List<WatchProduct> = emptyList(),
    /** The person's designs, newest first. */
    val designs: List<WatchDesign> = emptyList(),
    /** Earned badges, newest first, and how many there are in all. */
    val badges: List<WatchBadge> = emptyList(),
    val badgeTotal: Int = 0,
) {
    /** The order the tile shows: ready to collect first, then the most recently changed one still going. */
    val headline: WatchOrder?
        get() = orders.filter { it.group == WatchOrderGroup.Ready }.maxByOrNull { it.updatedAt }
            ?: orders.filter { it.group == WatchOrderGroup.Active || it.group == WatchOrderGroup.Waiting }.maxByOrNull { it.updatedAt }

    companion object {
        /** Format version; a watch ignores copies newer than it understands. */
        const val VERSION = 1
        // Keeps a copy well under the Data Layer's message limit (about 100 KB).
        const val MAX_ORDERS = 20
        const val MAX_PIECES = 60
        const val MAX_NEWS = 8
        const val MAX_TEXT = 280
        const val MAX_EVENTS = 12
        const val MAX_DESIGN = 1200
        const val MAX_PRODUCTS = 40
        const val MAX_DESIGNS = 6
        const val MAX_BADGES = 12
    }
}

/** JSON on the wire. Decoding never throws: anything unreadable is null or skipped. */
object WatchSnapshotCodec {
    fun encode(s: WatchSnapshot): ByteArray = JSONObject().apply {
        put("v", WatchSnapshot.VERSION)
        put("sentAt", s.sentAt)
        put("demo", s.demo)
        put("orders", JSONArray(s.orders.take(WatchSnapshot.MAX_ORDERS).map { o ->
            JSONObject().put("ref", o.reference).put("name", short(o.name)).put("status", short(o.status))
                .put("step", o.step).put("steps", o.steps).put("group", o.group.name).put("message", short(o.message))
                .put("pickup", o.pickupCode ?: JSONObject.NULL).put("updatedAt", o.updatedAt)
                .put("timeline", JSONArray(o.timeline.takeLast(WatchSnapshot.MAX_EVENTS).map { e ->
                    JSONObject().put("label", short(e.label)).put("at", e.at).put("message", short(e.message))
                }))
                .put("design", o.design?.takeIf { it.length <= WatchSnapshot.MAX_DESIGN } ?: JSONObject.NULL)
        }))
        put("pieces", JSONArray(s.pieces.take(WatchSnapshot.MAX_PIECES).map { p ->
            JSONObject().put("name", short(p.name)).put("kind", short(p.kind)).put("wood", short(p.wood)).put("serial", p.serial)
                .put("made", p.made).put("registeredAt", p.registeredAt).put("personalisation", short(p.personalisation))
                .put("favourite", p.favourite).put("sample", p.sample)
        }))
        put("news", JSONArray(s.news.take(WatchSnapshot.MAX_NEWS).map { n ->
            JSONObject().put("title", short(n.title)).put("tag", short(n.tag)).put("summary", short(n.summary))
        }))
        put("updates", JSONArray(s.updates.map(::short)))
        s.appearance?.let { a ->
            put("appearance", JSONObject().put("theme", a.theme).put("customMain", a.customMain).put("customAccent", a.customAccent)
                .put("textScale", a.textScale.toDouble()).put("bold", a.bold).put("highContrast", a.highContrast)
                .put("reduceMotion", a.reduceMotion).put("haptics", a.haptics)
                .put("animationStrength", a.animationStrength).put("motionStyle", a.motionStyle)
                .put("pageTransition", a.pageTransition).put("font", a.font).put("borders", a.borders).put("borderLevel", a.borderLevel)
                .put("highlight", a.highlight).put("performance", a.performance)
                .apply { a.dark?.let { put("dark", it) } })
        }
        put("products", JSONArray(s.products.take(WatchSnapshot.MAX_PRODUCTS).map { p ->
            JSONObject().put("id", p.id).put("name", short(p.name)).put("category", p.category).put("tagline", short(p.tagline))
                .put("price", short(p.price)).put("from", p.startingPrice).put("woods", JSONArray(p.woods.map(::short)))
                .put("materials", short(p.materials)).put("availability", short(p.availability)).put("group", p.group.name)
                .put("featured", p.featured).put("dimensions", short(p.dimensions))
        }))
        put("designs", JSONArray(s.designs.take(WatchSnapshot.MAX_DESIGNS).map { d ->
            JSONObject().put("name", short(d.name)).put("category", d.category).put("updatedAt", d.updatedAt).put("complete", d.complete).put("id", d.id)
                .put("design", d.design?.takeIf { it.length <= WatchSnapshot.MAX_DESIGN } ?: JSONObject.NULL)
        }))
        put("badges", JSONArray(s.badges.take(WatchSnapshot.MAX_BADGES).map { b ->
            JSONObject().put("title", short(b.title)).put("description", short(b.description)).put("shape", b.shape).put("tone", b.tone)
                .put("unlockedAt", b.unlockedAt)
        }))
        put("badgeTotal", s.badgeTotal)
    }.toString().toByteArray(Charsets.UTF_8)

    /** True when [bytes] is a copy in a newer format than this app understands (the watch app needs updating). */
    fun isNewer(bytes: ByteArray?): Boolean = runCatching {
        JSONObject(String(bytes ?: return false, Charsets.UTF_8)).optInt("v", 0) > WatchSnapshot.VERSION
    }.getOrDefault(false)

    fun decode(bytes: ByteArray?): WatchSnapshot? = runCatching {
        val o = JSONObject(String(bytes ?: return null, Charsets.UTF_8))
        if (o.optInt("v", 0) !in 1..WatchSnapshot.VERSION) return null
        WatchSnapshot(
            sentAt = o.optLong("sentAt"),
            demo = o.optBoolean("demo"),
            orders = o.optJSONArray("orders").objects().mapNotNull { j ->
                val ref = j.optString("ref").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val group = WatchOrderGroup.entries.firstOrNull { it.name == j.optString("group") } ?: return@mapNotNull null
                WatchOrder(
                    reference = ref, name = j.optString("name"), status = j.optString("status"),
                    step = j.optInt("step"), steps = j.optInt("steps"), group = group, message = j.optString("message"),
                    pickupCode = if (j.isNull("pickup")) null else j.optString("pickup").takeIf { it.isNotBlank() },
                    updatedAt = j.optLong("updatedAt"),
                    timeline = j.optJSONArray("timeline").objects().mapNotNull { e ->
                        val label = e.optString("label").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                        WatchEvent(label, e.optLong("at"), e.optString("message"))
                    },
                    design = if (j.isNull("design")) null else j.optString("design").takeIf { it.isNotBlank() },
                )
            },
            pieces = o.optJSONArray("pieces").objects().mapNotNull { j ->
                val name = j.optString("name").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                WatchPiece(
                    name = name, kind = j.optString("kind"), wood = j.optString("wood"), serial = j.optString("serial"),
                    made = j.optString("made"), registeredAt = j.optLong("registeredAt"), personalisation = j.optString("personalisation"),
                    favourite = j.optBoolean("favourite"), sample = j.optBoolean("sample"),
                )
            },
            news = o.optJSONArray("news").objects().mapNotNull { j ->
                val title = j.optString("title").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                WatchNews(title, j.optString("tag"), j.optString("summary"))
            },
            updates = o.optJSONArray("updates")?.let { a -> (0 until a.length()).mapNotNull { a.optString(it).takeIf(String::isNotBlank) } }.orEmpty(),
            appearance = o.optJSONObject("appearance")?.let { a ->
                WatchAppearance(
                    theme = a.optString("theme", "Woodimension"), customMain = a.optInt("customMain"), customAccent = a.optInt("customAccent"),
                    textScale = a.optDouble("textScale", 1.0).toFloat().coerceIn(0.8f, 1.5f), bold = a.optBoolean("bold"),
                    highContrast = a.optBoolean("highContrast"), reduceMotion = a.optBoolean("reduceMotion"), haptics = a.optBoolean("haptics", true),
                    animationStrength = a.optInt("animationStrength", 5).coerceIn(0, 11), motionStyle = a.optString("motionStyle", "Jelly"),
                    pageTransition = a.optString("pageTransition", "Slide"), font = a.optString("font", "Rounded"),
                    borders = a.optBoolean("borders"), borderLevel = a.optInt("borderLevel", 1).coerceIn(0, 4),
                    highlight = a.optInt("highlight", 2).coerceIn(0, 4), performance = a.optString("performance", "Default"),
                    dark = if (a.has("dark")) a.optBoolean("dark", true) else null,
                )
            },
            products = o.optJSONArray("products").objects().mapNotNull { j ->
                val id = j.optString("id").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val name = j.optString("name").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                WatchProduct(
                    id = id, name = name, category = j.optString("category"), tagline = j.optString("tagline"), price = j.optString("price"),
                    startingPrice = j.optInt("from"),
                    woods = j.optJSONArray("woods")?.let { a -> (0 until a.length()).mapNotNull { a.optString(it).takeIf(String::isNotBlank) } }.orEmpty(),
                    materials = j.optString("materials"), availability = j.optString("availability"),
                    group = WatchProductGroup.entries.firstOrNull { it.name == j.optString("group") } ?: WatchProductGroup.AvailableNow,
                    featured = j.optBoolean("featured"), dimensions = j.optString("dimensions"),
                )
            },
            designs = o.optJSONArray("designs").objects().mapNotNull { j ->
                val name = j.optString("name").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                WatchDesign(
                    name = name, category = j.optString("category"), updatedAt = j.optLong("updatedAt"), complete = j.optBoolean("complete"),
                    design = if (j.isNull("design")) null else j.optString("design").takeIf { it.isNotBlank() },
                    id = j.optLong("id"),
                )
            },
            badges = o.optJSONArray("badges").objects().mapNotNull { j ->
                val title = j.optString("title").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                WatchBadge(title, j.optString("description"), j.optString("shape"), j.optString("tone"), j.optLong("unlockedAt"))
            },
            badgeTotal = o.optInt("badgeTotal"),
        )
    }.getOrNull()

    private fun short(text: String): String = text.trim().let { if (it.length <= WatchSnapshot.MAX_TEXT) it else it.take(WatchSnapshot.MAX_TEXT - 1).trimEnd() + "…" }

    private fun JSONArray?.objects(): List<JSONObject> = if (this == null) emptyList() else (0 until length()).mapNotNull { optJSONObject(it) }
}
