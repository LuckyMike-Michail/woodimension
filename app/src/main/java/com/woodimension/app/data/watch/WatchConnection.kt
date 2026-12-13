package com.woodimension.app.data.watch

import android.content.Context
import com.google.android.gms.tasks.Task
import com.google.android.gms.wearable.CapabilityClient
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.Wearable
import com.google.android.gms.wearable.WearableListenerService
import com.woodimension.app.WoodimensionApplication
import com.woodimension.app.data.model.Announcement
import com.woodimension.app.data.model.HomeNotice
import com.woodimension.app.data.model.Order
import com.woodimension.app.data.model.OrderCategory
import com.woodimension.app.data.model.OrderStage
import com.woodimension.app.data.model.RegisteredProduct
import com.woodimension.app.data.model.startingPriceEuro
import com.woodimension.app.data.orders.CollectionCode
import com.woodimension.shared.watch.PairAnswer
import com.woodimension.shared.watch.WatchLink
import com.woodimension.shared.watch.WatchNews
import com.woodimension.shared.watch.WatchOrder
import com.woodimension.shared.watch.WatchOrderGroup
import com.woodimension.shared.watch.WatchPiece
import com.woodimension.shared.watch.WatchSnapshot
import com.woodimension.shared.watch.WatchSnapshotCodec
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.time.Instant
import kotlin.coroutines.resume

/** Works out the watch's copy from what's saved on the phone. No private codes, no contact details. */
object WatchSnapshotBuilder {
    /**
     * The phone's appearance, for a watch set to "Match my phone". [systemDark] is the phone's system dark mode, used
     * when the app follows the system.
     */
    fun appearance(p: com.woodimension.app.data.model.UserPreferences, systemDark: Boolean): com.woodimension.shared.watch.WatchAppearance =
        com.woodimension.shared.watch.WatchAppearance(
            theme = if (p.colorTheme == com.woodimension.app.data.model.ColorTheme.Wallpaper) "WatchFace" else p.colorTheme.name,
            customMain = p.customMainColor, customAccent = p.customAccentColor, textScale = p.textScale.factor,
            bold = p.boldText, highContrast = p.highContrast, reduceMotion = p.reducedMotion, haptics = p.hapticsEnabled,
            animationStrength = p.animationStrength, motionStyle = p.pillAnimation.name,
            pageTransition = p.pageTransition.name, font = p.appFont.name, borders = p.buttonBorders, borderLevel = p.buttonBorderLevel,
            highlight = p.highlightLevel, performance = p.performanceMode.name,
            dark = when (p.themeMode) {
                com.woodimension.app.data.model.ThemeMode.System -> systemDark
                com.woodimension.app.data.model.ThemeMode.Light -> false
                com.woodimension.app.data.model.ThemeMode.Dark -> true
            },
        )

    fun build(
        orders: List<Order>, pieces: List<RegisteredProduct>, news: List<Announcement>, notices: List<HomeNotice>, demo: Boolean, now: Instant,
        appearance: com.woodimension.shared.watch.WatchAppearance? = null,
        products: List<com.woodimension.app.data.model.CatalogProduct> = emptyList(),
        designs: List<com.woodimension.app.data.model.Design> = emptyList(),
        achievements: List<com.woodimension.app.data.model.AchievementState> = emptyList(),
    ): WatchSnapshot {
        val watchOrders = orders.mapNotNull { order ->
            val group = when (order.category) {
                OrderCategory.AwaitingApproval -> WatchOrderGroup.Waiting
                OrderCategory.Active -> WatchOrderGroup.Active
                OrderCategory.ReadyForCollection -> WatchOrderGroup.Ready
                OrderCategory.Completed -> WatchOrderGroup.Done
                OrderCategory.Closed -> WatchOrderGroup.Closed
                OrderCategory.Drafts -> return@mapNotNull null
            }
            WatchOrder(
                reference = order.reference,
                name = order.productName,
                status = order.issue?.label ?: order.stage.label,
                step = order.stage.ordinal + 1,
                steps = OrderStage.entries.size,
                group = group,
                message = order.message,
                pickupCode = if (CollectionCode.isShown(order)) CollectionCode.contents(order) else null,
                updatedAt = order.updatedAt.toEpochMilli(),
                timeline = order.events.sortedBy { it.at }.map { e ->
                    com.woodimension.shared.watch.WatchEvent(
                        label = e.issue?.label ?: e.stage?.label ?: "Update",
                        at = e.at.toEpochMilli(),
                        message = e.message,
                    )
                },
                // Only what a preview needs; the design's own reference stays on the phone.
                design = com.woodimension.app.data.model.DesignWire.toJson(order.design.copy(reference = "")).toString(),
            )
        }
            // Orders still going come first, so a long history never pushes them out of the copy.
            .sortedWith(compareBy<WatchOrder> { it.group == WatchOrderGroup.Done || it.group == WatchOrderGroup.Closed }.thenByDescending { it.updatedAt })
            .take(WatchSnapshot.MAX_ORDERS)
        val watchPieces = pieces.sortedByDescending { it.registeredAt }.take(WatchSnapshot.MAX_PIECES).map { p ->
            WatchPiece(
                name = p.productName,
                kind = p.category.shortName,
                wood = p.woodType.displayName,
                serial = p.serialNumber,
                made = p.manufacturingDate?.toString().orEmpty(),
                registeredAt = p.registeredAt.toEpochMilli(),
                personalisation = p.personalisation,
                favourite = p.isFavourite,
                sample = p.isDemo,
            )
        }
        val watchNews = news.sortedByDescending { it.featured }.take(WatchSnapshot.MAX_NEWS).map { WatchNews(it.title, it.tag, it.summary) }
        val updates = notices.map { notice ->
            when (notice) {
                is HomeNotice.Maintenance -> notice.text
                is HomeNotice.Notice -> notice.text
                is HomeNotice.UpdateAvailable ->
                    if (notice.required) "Please update Woodimension on your phone to ${notice.versionName}."
                    else "Woodimension ${notice.versionName} is out. Update it on your phone."
            }
        }
        return WatchSnapshot(
            now.toEpochMilli(), watchOrders, watchPieces, watchNews, updates, demo, appearance,
            products = products(products),
            designs = designs.sortedByDescending { it.updatedAt }.take(WatchSnapshot.MAX_DESIGNS).map { d ->
                com.woodimension.shared.watch.WatchDesign(
                    name = d.name, category = d.category.id, updatedAt = d.updatedAt.toEpochMilli(), complete = d.isComplete,
                    // Only what a preview needs; the design's own reference stays on the phone.
                    design = com.woodimension.app.data.model.DesignWire.toJson(d.copy(reference = "")).toString(),
                    // Its number on this phone, so the watch can open it here again ("Resume on phone").
                    id = d.id,
                )
            },
            badges = achievements.filter { it.isUnlocked }.sortedByDescending { it.unlockedAt }.take(WatchSnapshot.MAX_BADGES).map { a ->
                com.woodimension.shared.watch.WatchBadge(
                    a.definition.title, a.definition.description, a.definition.shape.name, a.definition.tone.name, a.unlockedAt?.toEpochMilli() ?: 0,
                )
            },
            badgeTotal = achievements.size,
        )
    }

    /** The Shop, featured first (as the phone's Shop shows it), with what the watch's filter needs. */
    fun products(products: List<com.woodimension.app.data.model.CatalogProduct>): List<com.woodimension.shared.watch.WatchProduct> =
        products.sortedWith(compareBy({ !it.featured }, { com.woodimension.app.data.model.ShopAvailability.of(it).ordinal }))
            .take(WatchSnapshot.MAX_PRODUCTS)
            .map { p ->
                com.woodimension.shared.watch.WatchProduct(
                    id = p.id, name = p.name, category = p.category.id, tagline = p.tagline, price = p.priceLabel,
                    startingPrice = p.startingPriceEuro,
                    woods = p.woods.map { it.displayName }, materials = p.materialsLabel, availability = p.availability.label,
                    group = when (com.woodimension.app.data.model.ShopAvailability.of(p)) {
                        com.woodimension.app.data.model.ShopAvailability.AvailableNow -> com.woodimension.shared.watch.WatchProductGroup.AvailableNow
                        com.woodimension.app.data.model.ShopAvailability.ComingSoon -> com.woodimension.shared.watch.WatchProductGroup.ComingSoon
                        com.woodimension.app.data.model.ShopAvailability.NotMadeNow -> com.woodimension.shared.watch.WatchProductGroup.NotMadeNow
                    },
                    featured = p.featured, dimensions = p.dimensions.orEmpty(),
                )
            }
}

/** The phone's side of the link with one paired watch. */
data class WatchLinkState(
    /** The paired watch's Wear OS node id; null = no watch paired. */
    val watchId: String? = null,
    val watchName: String = "",
    val lastSyncedAt: Long = 0,
    /** The last copy didn't reach the watch (it may be out of range). */
    val lastSyncFailed: Boolean = false,
) {
    val paired: Boolean get() = watchId != null
}

/** What the phone found when looking for watches. */
enum class WatchSearch { NoWatch, NoApp, Ready }

sealed interface PairOutcome {
    data class Paired(val watchName: String) : PairOutcome
    data object WrongCode : PairOutcome
    data object NewCodeOnWatch : PairOutcome
    data object WatchTaken : PairOutcome
    data object NoWatch : PairOutcome
    data object Failed : PairOutcome
}

/**
 * Pairing with a Woodimension watch, and sending it a read-only copy whenever something changes.
 * The copy goes straight to the watch over Wear OS's own phone–watch link; nothing reaches Woodimension.
 */
class WatchConnection(context: Context, private val snapshot: suspend () -> WatchSnapshot) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("wear_watch", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(
        WatchLinkState(prefs.getString(KEY_WATCH, null), prefs.getString(KEY_NAME, "").orEmpty(), prefs.getLong(KEY_SYNCED, 0)),
    )
    val state: StateFlow<WatchLinkState> = _state.asStateFlow()

    /** Is there a connected watch, and does it have Woodimension? */
    suspend fun search(): WatchSearch {
        val connected = Wearable.getNodeClient(appContext).connectedNodes.awaitOrNull().orEmpty()
        if (connected.isEmpty()) return WatchSearch.NoWatch
        return if (watchesWithApp().isEmpty()) WatchSearch.NoApp else WatchSearch.Ready
    }

    /** Sends [code] to the watches that have Woodimension; the one showing it pairs. */
    suspend fun pair(code: String): PairOutcome {
        val watches = watchesWithApp()
        if (watches.isEmpty()) return PairOutcome.NoWatch
        val answers = mutableListOf<PairAnswer?>()
        for (watch in watches) {
            val answer = PairAnswer.from(
                Wearable.getMessageClient(appContext).sendRequest(watch.id, WatchLink.PATH_PAIR, code.toByteArray(Charsets.UTF_8)).awaitOrNull(),
            )
            if (answer == PairAnswer.Ok) {
                prefs.edit().putString(KEY_WATCH, watch.id).putString(KEY_NAME, watch.displayName).apply()
                _state.value = WatchLinkState(watch.id, watch.displayName)
                sync()
                return PairOutcome.Paired(watch.displayName)
            }
            answers += answer
        }
        return when {
            PairAnswer.NewCode in answers -> PairOutcome.NewCodeOnWatch
            PairAnswer.Wrong in answers -> PairOutcome.WrongCode
            PairAnswer.Taken in answers -> PairOutcome.WatchTaken
            else -> PairOutcome.Failed
        }
    }

    /** Sends the paired watch a fresh copy. False if no watch is paired or it can't be reached. */
    suspend fun sync(): Boolean {
        val watch = _state.value.watchId ?: return false
        val bytes = WatchSnapshotCodec.encode(snapshot())
        val sent = Wearable.getMessageClient(appContext).sendMessage(watch, WatchLink.PATH_SNAPSHOT, bytes).awaitOrNull() != null
        if (_state.value.watchId != watch) return sent
        if (sent) {
            val now = System.currentTimeMillis()
            prefs.edit().putLong(KEY_SYNCED, now).apply()
            _state.value = _state.value.copy(lastSyncedAt = now, lastSyncFailed = false)
        } else {
            _state.value = _state.value.copy(lastSyncFailed = true)
        }
        return sent
    }

    /** Unpairs: the watch wipes its copy if it can be reached (and shows a new code when it's next opened). */
    suspend fun unpair() {
        _state.value.watchId?.let { Wearable.getMessageClient(appContext).sendMessage(it, WatchLink.PATH_UNPAIR, ByteArray(0)).awaitOrNull() }
        clear()
    }

    /** The watch said it forgot this phone. */
    fun watchForgot(from: String) {
        if (from == _state.value.watchId) clear()
    }

    fun isPairedWatch(from: String): Boolean = from == _state.value.watchId

    private fun clear() {
        prefs.edit().clear().apply()
        _state.value = WatchLinkState()
    }

    private suspend fun watchesWithApp() =
        Wearable.getCapabilityClient(appContext).getCapability(WatchLink.CAPABILITY_WATCH, CapabilityClient.FILTER_REACHABLE)
            .awaitOrNull()?.nodes.orEmpty().toList()

    private companion object {
        const val KEY_WATCH = "watch"
        const val KEY_NAME = "name"
        const val KEY_SYNCED = "synced_at"
    }
}

/** The watch asking for a fresh copy, or saying it forgot this phone. Only the paired watch is answered. */
class WatchListenerService : WearableListenerService() {
    override fun onMessageReceived(event: MessageEvent) {
        val watch = (application as WoodimensionApplication).container.watch
        when (event.path) {
            WatchLink.PATH_SYNC_REQUEST -> if (watch.isPairedWatch(event.sourceNodeId)) runBlocking { withTimeoutOrNull(20_000) { watch.sync() } }
            WatchLink.PATH_UNPAIR -> watch.watchForgot(event.sourceNodeId)
        }
    }
}

/** Waits for a Play services task; null if it failed (e.g. no Wear OS on this phone). */
internal suspend fun <T> Task<T>.awaitOrNull(): T? = runCatching {
    suspendCancellableCoroutine { cont ->
        addOnCompleteListener { task ->
            if (!task.isSuccessful) android.util.Log.w("WoodimensionWatch", "Wear OS call failed: ${task.exception?.javaClass?.simpleName}: ${task.exception?.message}")
            cont.resume(if (task.isSuccessful) task.result else null)
        }
    }
}.getOrNull()
