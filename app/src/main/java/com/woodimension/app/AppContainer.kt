package com.woodimension.app

import android.content.Context
import com.woodimension.app.data.backup.BackupManager
import com.woodimension.app.data.care.CareReminderWorker
import com.woodimension.app.data.care.CareReminders
import com.woodimension.app.data.content.DemoCodes
import com.woodimension.app.data.local.WoodimensionDatabase
import com.woodimension.app.data.model.NotificationCategory
import com.woodimension.app.data.notifications.ForegroundTracker
import com.woodimension.app.data.notifications.Notifier
import com.woodimension.app.data.preferences.StudioDraftStore
import com.woodimension.app.data.remote.DemoServices
import com.woodimension.app.data.remote.OrderService
import com.woodimension.app.data.remote.PollService
import com.woodimension.app.data.remote.UnavailableOrderService
import com.woodimension.app.data.remote.UnavailablePollService
import com.woodimension.app.data.repository.UnavailableProductCodeVerifier
import com.woodimension.app.data.preferences.UserPreferencesRepository
import com.woodimension.app.data.repository.AchievementEvaluator
import com.woodimension.app.data.repository.AchievementRepository
import com.woodimension.app.data.repository.CatalogRepository
import com.woodimension.app.data.repository.CollectionRepository
import com.woodimension.app.data.repository.DefaultRegistrationRepository
import com.woodimension.app.data.repository.DemoProductCodeVerifier
import com.woodimension.app.data.repository.DesignRepository
import com.woodimension.app.data.repository.LocalCatalogRepository
import com.woodimension.app.data.repository.OrderRepository
import com.woodimension.app.data.repository.PollRepository
import com.woodimension.app.data.repository.ProductCodeVerifier
import com.woodimension.app.data.repository.RegistrationRepository
import com.woodimension.app.data.update.UpdateChecker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collectLatest

/**
 * Simple manual dependency container. Swap implementations here (for example a
 * server-backed [ProductCodeVerifier] or [OrderService]) without touching the UI layer.
 */
class AppContainer(context: Context, foreground: ForegroundTracker) {
    private val appContext = context.applicationContext

    /** Work that outlives any one screen (badge checks, notifications). */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val database: WoodimensionDatabase by lazy { WoodimensionDatabase.build(appContext) }

    val preferences: UserPreferencesRepository by lazy { UserPreferencesRepository(appContext) }
    val achievements: AchievementRepository by lazy { AchievementRepository(database.achievementDao()) }
    val catalog: CatalogRepository by lazy {
        // With an online service: the products Woodimension publishes (saved on the phone, refreshed at launch), and
        // the built-in samples until something is published. Without one (demo): the samples, as always.
        val source = com.woodimension.app.data.cloud.CloudBootstrap.productSource(appContext)
        if (source == null) {
            LocalCatalogRepository()
        } else {
            com.woodimension.app.data.repository.CloudCatalogRepository(
                LocalCatalogRepository(), source, java.io.File(appContext.filesDir, "catalog-cache.json"),
                newsSource = com.woodimension.app.data.cloud.CloudBootstrap.newsSource(appContext),
                newsCacheFile = java.io.File(appContext.filesDir, "news-cache.json"),
                labsSource = com.woodimension.app.data.cloud.CloudBootstrap.labsSource(appContext),
                labsCacheFile = java.io.File(appContext.filesDir, "labs-cache.json"),
            )
                .also { repository -> appScope.launch { repository.refresh() } }
        }
    }
    /** The staff switches and the new-version notice (read only; off when there is no online service or it can't connect). */
    val remoteSettings: com.woodimension.app.data.repository.RemoteSettingsRepository by lazy {
        val code = runCatching { androidx.core.content.pm.PackageInfoCompat.getLongVersionCode(appContext.packageManager.getPackageInfo(appContext.packageName, 0)).toInt() }.getOrDefault(0)
        com.woodimension.app.data.repository.RemoteSettingsRepository(
            com.woodimension.app.data.cloud.CloudBootstrap.settingsSource(appContext), java.io.File(appContext.filesDir, "settings-cache.json"), code,
        )
    }
    val collection: CollectionRepository by lazy {
        CollectionRepository(database.registeredProductDao(), achievements, onCareDone = { evaluator.refresh() })
    }
    val designs: DesignRepository by lazy { DesignRepository(database.designDao(), achievements) }

    val notifier: Notifier by lazy { Notifier(appContext, foreground) }

    /**
     * The phone's anonymous online identity. Only debug builds have a backend (the local
     * emulators); release and demo builds use a stub that never contacts anything.
     */
    val cloudIdentity: com.woodimension.app.data.cloud.CloudIdentity by lazy {
        com.woodimension.app.data.cloud.CloudBootstrap.identity(appContext)
    }

    /** Care reminders: the daily check that sends the ones that are due. */
    val careReminders: CareReminders by lazy { CareReminders(database.registeredProductDao(), preferences, notifier) }

    /**
     * DEMONSTRATION verifier in debug and demo builds. Release builds contain no demo codes,
     * so they report that registration isn't available yet. Replace with a server-backed
     * verifier for production.
     */
    private val codeVerifier: ProductCodeVerifier by lazy {
        // The server checks and claims codes where there is one; demo builds check the bundled demonstration codes.
        com.woodimension.app.data.cloud.CloudBootstrap.codeVerifier(appContext)
            ?: if (DemoCodes.records.isEmpty()) UnavailableProductCodeVerifier() else DemoProductCodeVerifier()
    }

    /**
     * Ordering and voting. Release builds: "not set up yet" until Woodimension's server exists
     * (RemoteConfig). Debug and demo builds: labelled sample services kept on the phone.
     */
    private val orderService: OrderService by lazy {
        // Debug builds: the local backend. Demo: sample orders on the phone. Release: "not set up yet".
        com.woodimension.app.data.cloud.CloudBootstrap.orderService(appContext)
            ?: DemoServices.orderService(appContext)
            ?: UnavailableOrderService()
    }
    private val pollService: PollService by lazy {
        com.woodimension.app.data.cloud.CloudBootstrap.pollService(appContext) ?: DemoServices.pollService(appContext) ?: UnavailablePollService()
    }

    /** Push messages (news, polls, order updates): only in release builds with a configured project. */
    private val pushRegistrar: com.woodimension.app.data.remote.PushRegistrar by lazy {
        com.woodimension.app.data.cloud.CloudBootstrap.pushRegistrar(appContext) ?: com.woodimension.app.data.remote.NoPushRegistrar
    }
    val pushAvailable: Boolean get() = pushRegistrar.isAvailable

    /** Makes the phone's push sign-ups match the customer's notification switches. Safe to call any time. */
    fun syncPush() {
        if (!pushRegistrar.isAvailable) return
        appScope.launch {
            runCatching { pushRegistrar.sync(preferences.preferences.first().notifications, notifier.permissionGranted()) }
        }
    }

    val orders: OrderRepository by lazy {
        OrderRepository(database.orderDao(), orderService, onOrdersRefreshed = { evaluator.refreshOrders(it) })
    }
    val polls: PollRepository by lazy { PollRepository(pollService) }

    /** Optional messages to Woodimension. Release builds with a project only; demo builds can't send. */
    val support: com.woodimension.app.data.repository.SupportRepository by lazy {
        com.woodimension.app.data.repository.SupportRepository(
            com.woodimension.app.data.cloud.CloudBootstrap.supportService(appContext) ?: com.woodimension.app.data.remote.UnavailableSupportService(),
        )
    }

    /** Checks badges that depend on the whole collection, orders and learning progress. */
    val evaluator: AchievementEvaluator by lazy {
        AchievementEvaluator(achievements, collection, { orders.orders }, preferences, { catalog.careGuides() })
    }

    /** Checks for a newer release on GitHub (only when the user asks). */
    val updates: UpdateChecker by lazy { UpdateChecker() }

    /** Autosaved, unsaved Creative Studio work. */
    val studioDrafts: StudioDraftStore by lazy { StudioDraftStore(appContext) }
    /** The basket: designs to send together as one request (on this phone only). */
    val basket: com.woodimension.app.data.preferences.BasketStore by lazy { com.woodimension.app.data.preferences.BasketStore(appContext) }

    /** The installed version, e.g. "0.2.9" (written into exports and request PDFs). */
    val appVersion: String by lazy {
        runCatching { appContext.packageManager.getPackageInfo(appContext.packageName, 0).versionName }.getOrNull().orEmpty()
    }

    /** Profile › Your data: export, restore and delete all. */
    val backup: BackupManager by lazy { BackupManager(appContext, database, preferences, studioDrafts, appVersion) }

    val registration: RegistrationRepository by lazy {
        DefaultRegistrationRepository(codeVerifier, database.registeredProductDao(), achievements) {
            evaluator.refresh()
            notify(NotificationCategory.Registration, "Product registered", "Your piece is in your collection, with its Woodimension Passport.")
        }
    }

    /** Giving pieces to someone else, and receiving them. Demo builds: a sample service; release: "not set up yet". */
    val gifts: com.woodimension.app.data.repository.GiftRepository by lazy {
        com.woodimension.app.data.repository.GiftRepository(
            com.woodimension.app.data.cloud.CloudBootstrap.transferService(appContext)
                ?: DemoServices.transferService(appContext) ?: com.woodimension.app.data.remote.UnavailableTransferService(),
            database.registeredProductDao(),
            collection,
            appContext.getSharedPreferences("gift_offers", android.content.Context.MODE_PRIVATE),
        ) {
            achievements.unlock(com.woodimension.app.data.model.AchievementId.FirstCreation)
            evaluator.refresh()
        }
    }

    /** Optional update reminders (Check for updates › Update reminders). */
    val updateReminders: com.woodimension.app.data.update.UpdateReminders by lazy {
        com.woodimension.app.data.update.UpdateReminders(
            appContext, updates, preferences, notifier, appVersion, com.woodimension.app.data.content.isDemoBuild,
        )
    }

    /**
     * The phone's system dark mode, kept up to date by [WoodimensionApplication.onConfigurationChanged], so a watch
     * matching the phone turns light or dark with it (when the app follows the system).
     */
    val systemDark = kotlinx.coroutines.flow.MutableStateFlow(isNight(context.resources.configuration))

    /** Woodimension for Wear OS: the paired watch and the read-only copy it's sent (straight to the watch, never online). */
    val watch: com.woodimension.app.data.watch.WatchConnection by lazy {
        com.woodimension.app.data.watch.WatchConnection(appContext) {
            com.woodimension.app.data.watch.WatchSnapshotBuilder.build(
                orders.orders.first(), collection.products.first(), catalog.announcementFlow.first(),
                remoteSettings.notices.first(), com.woodimension.app.data.content.isDemoBuild, java.time.Instant.now(),
                com.woodimension.app.data.watch.WatchSnapshotBuilder.appearance(preferences.preferences.first(), systemDark.value),
                products = runCatching { catalog.products() }.getOrDefault(emptyList()),
                designs = designs.designs.first(),
                achievements = achievements.achievements.first(),
            )
        }
    }

    /** Starts app-wide work: badge check at start-up and optional unlock notifications. */
    fun start() {
        CareReminderWorker.schedule(appContext)
        // Pieces Woodimension verified before it sent serial numbers back: ask once for their serial, so their passports,
        // NFC tags and gifts work. A few per start, so this never uses up the hourly limit on registration attempts.
        if (com.woodimension.app.data.cloud.CloudBootstrap.codeVerifier(appContext) != null) {
            appScope.launch {
                runCatching {
                    val dao = database.registeredProductDao()
                    dao.verifiedWithoutSerial().take(3).forEach { piece ->
                        val found = codeVerifier.verify(piece.registrationCode) as? com.woodimension.app.data.repository.CodeVerification.Valid
                        found?.record?.serialNumber?.takeIf { it.isNotBlank() }?.let { dao.fillSerial(piece.id, it) }
                    }
                }
            }
        }
        // Keeps the daily update check in step with the setting (stopped when it's Off).
        appScope.launch { runCatching { updateReminders.schedule(preferences.preferences.first().updateReminder) } }
        // The home-screen widget follows orders and care reminders as they change (only if one is placed).
        appScope.launch {
            kotlinx.coroutines.flow.combine(orders.orders, collection.products) { o, p -> o to p }
                .distinctUntilChanged()
                .collect { runCatching { com.woodimension.app.widget.WoodimensionWidget.refresh(appContext) } }
        }
        appScope.launch { remoteSettings.refresh() }
        // A paired watch gets a fresh copy whenever orders, the collection, news or notices change.
        appScope.launch {
            kotlinx.coroutines.flow.combine(
                watch.state.map { it.watchId }.distinctUntilChanged(), orders.orders, collection.products, catalog.announcementFlow,
                kotlinx.coroutines.flow.combine(
                    remoteSettings.notices,
                    kotlinx.coroutines.flow.combine(preferences.preferences, systemDark) { p, d -> com.woodimension.app.data.watch.WatchSnapshotBuilder.appearance(p, d) },
                    designs.designs, achievements.achievements.map { list -> list.count { it.isUnlocked } },
                ) { u, a, d, b -> listOf(u, a, d, b) },
            ) { id, o, p, n, u -> listOf(id, o, p, n, u) }
                .distinctUntilChanged()
                .collectLatest { values ->
                    if (values[0] == null) return@collectLatest
                    kotlinx.coroutines.delay(1_500)
                    runCatching { watch.sync() }
                }
        }
        if (pushRegistrar.isAvailable) {
            // Whenever a notification switch (or the permission prompt) changes, the sign-ups follow.
            appScope.launch {
                preferences.preferences.map { it.notifications }.distinctUntilChanged().collect {
                    runCatching { pushRegistrar.sync(it, notifier.permissionGranted()) }
                }
            }
        }
        appScope.launch { runCatching { evaluator.refresh() } }
        appScope.launch {
            achievements.unlockEvents.collect { definition ->
                notify(NotificationCategory.Achievements, "Badge unlocked: ${definition.title}", definition.description)
            }
        }
    }

    companion object {
        fun isNight(config: android.content.res.Configuration): Boolean =
            (config.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES
    }

    private suspend fun notify(category: NotificationCategory, title: String, text: String) {
        val prefs = preferences.preferences.first().notifications
        notifier.show(category, prefs, title, text)
    }
}
