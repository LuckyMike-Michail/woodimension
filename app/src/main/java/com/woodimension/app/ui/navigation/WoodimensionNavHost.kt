package com.woodimension.app.ui.navigation

import com.woodimension.app.ui.discover.WoodCareScreen
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.navArgument
import com.woodimension.app.designsystem.theme.LocalReducedMotion
import com.woodimension.app.designsystem.theme.NavMotion
import com.woodimension.app.designsystem.theme.isPerformanceMode
import com.woodimension.app.ui.LocalTabTitleBar
import com.woodimension.app.ui.LocalTopBarInset
import com.woodimension.app.ui.TabTitleBar
import com.woodimension.app.ui.TabTitleBarHeight
import com.woodimension.app.ui.TabTitleBarState
import com.woodimension.app.ui.recordPages
import androidx.compose.ui.graphics.rememberGraphicsLayer
import com.woodimension.app.ui.catalog.CatalogueScreen
import com.woodimension.app.ui.catalog.ProductDetailScreen
import com.woodimension.app.ui.collection.CollectionScreen
import com.woodimension.app.ui.collection.OwnedProductScreen
import com.woodimension.app.ui.discover.CareGuideScreen
import com.woodimension.app.ui.discover.DiscoverScreen
import com.woodimension.app.ui.discover.LabsScreen
import com.woodimension.app.ui.discover.WoodDetailScreen
import com.woodimension.app.ui.home.HomeScreen
import com.woodimension.app.ui.onboarding.OnboardingScreen
import com.woodimension.app.ui.orders.OrderDetailScreen
import com.woodimension.app.ui.orders.OrdersScreen
import com.woodimension.app.ui.profile.AchievementDetailScreen
import com.woodimension.app.ui.profile.ExperimentalFeaturesScreen
import com.woodimension.app.ui.profile.YourDataScreen
import com.woodimension.app.ui.profile.NotificationSettingsScreen
import com.woodimension.app.ui.studio.DesignReviewScreen
import com.woodimension.app.ui.profile.AboutScreen
import com.woodimension.app.ui.profile.AppearanceScreen
import com.woodimension.app.ui.profile.DiagnosticsScreen
import com.woodimension.app.ui.profile.NavigationBarScreen
import com.woodimension.app.ui.profile.PerformanceScreen
import com.woodimension.app.ui.profile.UpdaterScreen
import com.woodimension.app.ui.profile.WhatsNewScreen
import com.woodimension.app.ui.profile.PrivacyScreen
import com.woodimension.app.ui.profile.ProfileScreen
import com.woodimension.app.ui.register.RegisterScreen
import com.woodimension.app.ui.studio.StudioScreen

/** Navigates to a top-level tab, keeping one copy of each tab and restoring its state. */
fun NavHostController.navigateToTopLevel(destination: TopLevelDestination) {
    navigate(destination.route) {
        // Home is the start screen, so going to it is a "back" move (the tab you're on is
        // popped). Don't pop Home itself to make it a forward move: its saved state would then
        // include the tab you left, and restoring it brought that tab back (or showed a blank
        // screen). Instead, the back transition (tabBackExit) slides the page you leave fully
        // out of the way, so Home is never covered and then suddenly revealed.
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/**
 * Pops back to the tab the current screen belongs to (the nearest tab screen below it), without
 * animating through the screens in between. Used before shortcuts from deeper screens to
 * another tab, so the tab being left is saved at its own screen.
 */
fun NavHostController.popToCurrentTab() {
    // Tab switches pop back to Home, so the stack holds Home and at most one other tab: that
    // one is the current tab if it's there, otherwise Home is. (Public API only: reading the
    // whole back stack is restricted to the navigation library itself.)
    val entries = TopLevelDestination.entries.mapNotNull { destination ->
        runCatching { getBackStackEntry(destination.registeredRoute) }.getOrNull()
    }
    val tab = entries.lastOrNull { it.destination.baseRoute != Routes.HOME } ?: entries.firstOrNull() ?: return
    if (currentBackStackEntry?.id != tab.id) popBackStack(tab.destination.id, inclusive = false)
}

/** The route a tab is registered under in the graph (Studio takes optional arguments). */
private val TopLevelDestination.registeredRoute: String
    get() = if (this == TopLevelDestination.Studio) Routes.STUDIO_PATTERN else route

private val NavBackStackEntry.isTopLevel: Boolean
    get() = destination.baseRoute?.let { it in topLevelRoutes } == true

/** Position of a tab in the navigation bar, or -1 for deeper screens. */
private val NavBackStackEntry.tabIndex: Int
    get() = TopLevelDestination.entries.indexOfFirst { it.route == destination.baseRoute }

private val deepFadeSpec = tween<Float>(durationMillis = NavMotion.DeepFadeInMillis)

private typealias NavScope = AnimatedContentTransitionScope<NavBackStackEntry>

/** True when moving between two tabs; then [tabForward] says whether the new tab is to the right. */
private val NavScope.isTabSwitch: Boolean get() = initialState.isTopLevel && targetState.isTopLevel
private val NavScope.tabForward: Boolean get() = targetState.tabIndex > initialState.tabIndex

/**
 * Switching tabs: the new page comes in from 75% of the width on the side of the tab you
 * tapped, fading in, while the old page drifts only 18% the other way and fades out fast, so
 * the two show through each other for a moment. Springs (not tweens) so a quick second tap
 * redirects the motion from where it is instead of queueing or snapping.
 */
private fun NavScope.tabEnter(performance: Boolean, rtl: Boolean): EnterTransition {
    // In right-to-left languages the tabs run right to left, so "forward" is to the left.
    val sign = if (tabForward != rtl) 1 else -1
    // Performance mode: a plain push from the full width. No fade, so neither page needs
    // drawing into an extra off-screen buffer on every frame.
    if (performance) {
        return slideInHorizontally(NavMotion.snappyPageSlide) { w -> sign * (w * NavMotion.SnappyPageEnterOffset).toInt() }
    }
    return slideInHorizontally(NavMotion.pageSlide) { w -> sign * (w * NavMotion.PageEnterOffset).toInt() } +
        fadeIn(NavMotion.pageFadeIn)
}

/**
 * Leaving a tab by going back to Home: tapping Home in the bar, or the system Back gesture.
 * Both are "back" moves, and the navigation library then draws the leaving page on top of
 * Home. So the leaving page slides fully off the side (instead of drifting a little) and
 * never covers Home, which slides in underneath as usual.
 */
private fun NavScope.tabBackExit(performance: Boolean, rtl: Boolean): ExitTransition {
    val sign = if (tabForward != rtl) -1 else 1
    val slide = slideOutHorizontally(if (performance) NavMotion.snappyPageSlide else NavMotion.pageSlide) { w -> sign * w }
    return if (performance) slide else slide + fadeOut(NavMotion.pageFadeOut)
}

private fun NavScope.tabExit(performance: Boolean, rtl: Boolean): ExitTransition {
    val sign = if (tabForward != rtl) -1 else 1
    if (performance) {
        return slideOutHorizontally(NavMotion.snappyPageSlide) { w -> sign * (w * NavMotion.SnappyPageExitOffset).toInt() }
    }
    return slideOutHorizontally(NavMotion.pageSlide) { w -> sign * (w * NavMotion.PageExitOffset).toInt() } +
        fadeOut(NavMotion.pageFadeOut)
}

/**
 * The app's screens plus the tab title bar. The title bar lives outside the NavHost so it
 * stays still (and crossfades) while the pages slide underneath it.
 */
@Composable
fun WoodimensionNavHost(navController: NavHostController, modifier: Modifier = Modifier, fadingBars: Boolean = false) {
    val titleBar = remember { TabTitleBarState() }
    // Experimental fading bar: the pages are recorded so the title bar can blur what's under it.
    val recorded = rememberGraphicsLayer()
    val pages = if (fadingBars) recorded else null
    val backStackEntry by navController.currentBackStackEntryAsState()

    Box(modifier) {
        CompositionLocalProvider(
            LocalTabTitleBar provides titleBar,
            LocalTopBarInset provides TabTitleBarHeight,
        ) {
            WoodimensionNavGraph(navController, Modifier.fillMaxSize().recordPages(pages))
        }
        TabTitleBar(
            currentRoute = backStackEntry?.destination?.baseRoute,
            state = titleBar,
            modifier = Modifier.align(Alignment.TopCenter),
            pages = pages,
        )
    }
}

@Composable
private fun WoodimensionNavGraph(navController: NavHostController, modifier: Modifier = Modifier) {
    val reducedMotion = LocalReducedMotion.current
    val performance = isPerformanceMode
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val start = AnimatedContentTransitionScope.SlideDirection.Start
    val end = AnimatedContentTransitionScope.SlideDirection.End
    val slide = if (performance) NavMotion.snappyPageSlide else NavMotion.deepSlide
    // Performance mode drops the fades on deeper screens too (slide only).
    val deepFadeIn: (Float) -> EnterTransition = { from -> if (performance) EnterTransition.None else fadeIn(deepFadeSpec, initialAlpha = from) }
    val deepFadeOut: (Float) -> ExitTransition = { to -> if (performance) ExitTransition.None else fadeOut(deepFadeSpec, targetAlpha = to) }

    // - Switching tabs: see tabEnter / tabExit. The whole page (cards, chips, the floating
    //   button) moves as one layer; the title bar and the navigation pill stay put.
    // - Opening a deeper screen slides it in from the right over the current one, which
    //   shifts a little to the left and dims slightly behind it. Going back reverses this.
    // These also drive predictive back: the screen follows your finger during the gesture.
    // Reduce motion (in-app or the system's "Remove animations") keeps a plain crossfade.
    val enter: NavScope.() -> EnterTransition = {
        when {
            reducedMotion -> fadeIn(NavMotion.reducedFade)
            isTabSwitch -> tabEnter(performance, rtl)
            else -> slideIntoContainer(start, slide) + deepFadeIn(0.4f)
        }
    }
    val exit: NavScope.() -> ExitTransition = {
        when {
            reducedMotion -> fadeOut(NavMotion.reducedFade)
            isTabSwitch -> tabExit(performance, rtl)
            else -> slideOutOfContainer(start, slide, targetOffset = { it / 4 }) + deepFadeOut(0.6f)
        }
    }
    val popEnter: NavScope.() -> EnterTransition = {
        when {
            reducedMotion -> fadeIn(NavMotion.reducedFade)
            isTabSwitch -> tabEnter(performance, rtl)
            else -> slideIntoContainer(end, slide, initialOffset = { it / 4 }) + deepFadeIn(0.6f)
        }
    }
    val popExit: NavScope.() -> ExitTransition = {
        when {
            reducedMotion -> fadeOut(NavMotion.reducedFade)
            isTabSwitch -> tabBackExit(performance, rtl)
            else -> slideOutOfContainer(end, slide) + deepFadeOut(0.4f)
        }
    }

    // Only while the screen is settled (resumed): a quick double tap on a back arrow used to
    // go back twice, closing the screen underneath as well.
    val back: () -> Unit = {
        if (navController.currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED) {
            navController.navigateUp()
        }
    }

    NavHost(
        navController = navController,
        startDestination = Routes.HOME,
        // Theme background behind the screens, so the bounce never shows the window colour.
        modifier = modifier.background(MaterialTheme.colorScheme.background),
        enterTransition = enter,
        exitTransition = exit,
        popEnterTransition = popEnter,
        popExitTransition = popExit,
    ) {
        composable(Routes.HOME) {
            HomeScreen(
                onRegisterProduct = { navController.navigate(Routes.REGISTER) },
                onOpenStudio = { navController.navigateToTopLevel(TopLevelDestination.Studio) },
                onOpenCollection = { navController.navigateToTopLevel(TopLevelDestination.Collection) },
                onOpenProfile = { navController.navigateToTopLevel(TopLevelDestination.Profile) },
                onOpenCatalogProduct = { navController.navigate(Routes.product(it)) },
                onOpenOwnedProduct = { navController.navigate(Routes.owned(it)) },
                onOpenWood = { navController.navigate(Routes.wood(it)) },
                onOpenCatalogue = { navController.navigate(Routes.CATALOGUE) },
                onOpenLabs = { navController.navigate(Routes.LABS) },
            )
        }
        composable(Routes.COLLECTION) {
            CollectionScreen(
                onRegisterProduct = { navController.navigate(Routes.REGISTER) },
                onOpenProduct = { navController.navigate(Routes.owned(it)) },
                onOpenAchievement = { navController.navigate(Routes.achievement(it)) },
                onOpenWoodCare = { navController.navigate(Routes.woodCare(it)) },
            )
        }
        composable(
            route = Routes.STUDIO_PATTERN,
            arguments = listOf(
                navArgument(Routes.ARG_DESIGN_ID) {
                    type = NavType.LongType
                    defaultValue = -1L
                },
                navArgument(Routes.ARG_CATEGORY) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
        ) {
            StudioScreen(
                onOpenReview = { navController.navigate(Routes.review(it)) },
                onOpenOrders = { navController.navigate(Routes.ORDERS) },
            )
        }
        composable(Routes.DISCOVER) {
            DiscoverScreen(
                onOpenWood = { navController.navigate(Routes.wood(it)) },
                onOpenGuide = { navController.navigate(Routes.care(it)) },
                onOpenProduct = { navController.navigate(Routes.product(it)) },
                onOpenCatalogue = { navController.navigate(Routes.CATALOGUE) },
                onOpenLabs = { navController.navigate(Routes.LABS) },
            )
        }
        composable(Routes.PROFILE) {
            ProfileScreen(
                onEditDesign = { id ->
                    navController.navigate(Routes.studio(designId = id)) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                    }
                },
                onOpenAbout = { navController.navigate(Routes.ABOUT) },
                onOpenPrivacy = { navController.navigate(Routes.PRIVACY) },
                onOpenAppearance = { navController.navigate(Routes.APPEARANCE) },
                onOpenPerformance = { navController.navigate(Routes.PERFORMANCE) },
                onOpenUpdates = { navController.navigate(Routes.UPDATES) },
                onOpenDiagnostics = { navController.navigate(Routes.DIAGNOSTICS) },
                onOpenWhatsNew = { navController.navigate(Routes.WHATS_NEW) },
                onReplayIntroduction = { navController.navigate(Routes.ONBOARDING) { launchSingleTop = true } },
                onOpenOrders = { navController.navigate(Routes.ORDERS) },
                onOpenNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                onOpenYourData = { navController.navigate(Routes.YOUR_DATA) },
                onOpenExperimental = { navController.navigate(Routes.EXPERIMENTAL) },
                onOpenAchievement = { navController.navigate(Routes.achievement(it)) },
            )
        }

        composable(Routes.REGISTER) {
            RegisterScreen(
                onBack = back,
                onViewProduct = { id ->
                    navController.navigate(Routes.owned(id)) {
                        popUpTo(Routes.REGISTER) { inclusive = true }
                    }
                },
            )
        }
        composable(
            Routes.OWNED_PATTERN,
            arguments = listOf(navArgument(Routes.ARG_PRODUCT_ID) { type = NavType.LongType }),
        ) { entry ->
            OwnedProductScreen(
                onBack = back,
                // Removing finishes a moment after the confirmation. Close this screen only if it's
                // still the one showing: if the user already went back, closing again would also
                // close the screen underneath.
                onRemoved = {
                    if (navController.currentBackStackEntry?.id == entry.id) navController.popBackStack()
                },
                onOpenWoodCare = { navController.navigate(Routes.woodCare(it)) },
            )
        }
        composable(
            Routes.WOOD_CARE_PATTERN,
            arguments = listOf(navArgument(Routes.ARG_WOOD_ID) { type = NavType.StringType }),
        ) { entry ->
            WoodCareScreen(woodId = entry.arguments?.getString(Routes.ARG_WOOD_ID).orEmpty(), onBack = back)
        }
        composable(
            Routes.PRODUCT_PATTERN,
            arguments = listOf(navArgument(Routes.ARG_PRODUCT_ID) { type = NavType.StringType }),
        ) {
            ProductDetailScreen(
                onBack = back,
                onDesign = { category ->
                    // Step back to this tab's own screen first, so the tab is saved without the
                    // product page on top. Otherwise tapping that tab later restored the product
                    // page (with no navigation bar) instead of showing the tab.
                    navController.popToCurrentTab()
                    navController.navigate(Routes.studio(category = category)) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                    }
                },
                onRegister = { navController.navigate(Routes.REGISTER) },
            )
        }
        composable(Routes.CATALOGUE) {
            CatalogueScreen(
                onBack = back,
                onOpenProduct = { navController.navigate(Routes.product(it)) },
            )
        }
        composable(
            Routes.WOOD_PATTERN,
            arguments = listOf(navArgument(Routes.ARG_WOOD_ID) { type = NavType.StringType }),
        ) { entry ->
            WoodDetailScreen(
                woodId = entry.arguments?.getString(Routes.ARG_WOOD_ID).orEmpty(),
                onBack = back,
            )
        }
        composable(
            Routes.CARE_PATTERN,
            arguments = listOf(navArgument(Routes.ARG_GUIDE_ID) { type = NavType.StringType }),
        ) { entry ->
            CareGuideScreen(
                guideId = entry.arguments?.getString(Routes.ARG_GUIDE_ID).orEmpty(),
                onBack = back,
            )
        }
        composable(Routes.LABS) { LabsScreen(onBack = back) }
        composable(Routes.ABOUT) { AboutScreen(onBack = back) }
        composable(Routes.PRIVACY) { PrivacyScreen(onBack = back) }
        composable(Routes.APPEARANCE) {
            AppearanceScreen(onBack = back, onOpenNavigationBar = { navController.navigate(Routes.NAVIGATION_BAR) })
        }
        composable(Routes.NAVIGATION_BAR) { NavigationBarScreen(onBack = back) }
        composable(Routes.PERFORMANCE) { PerformanceScreen(onBack = back) }
        composable(Routes.UPDATES) { UpdaterScreen(onBack = back) }
        composable(Routes.WHATS_NEW) { WhatsNewScreen(onBack = back) }
        composable(Routes.DIAGNOSTICS) { DiagnosticsScreen(onBack = back) }
        composable(Routes.NOTIFICATIONS) { NotificationSettingsScreen(onBack = back) }
        composable(Routes.EXPERIMENTAL) { ExperimentalFeaturesScreen(onBack = back) }
        composable(Routes.YOUR_DATA) { YourDataScreen(onBack = back) }
        composable(
            Routes.ACHIEVEMENT_PATTERN,
            arguments = listOf(navArgument(Routes.ARG_ACHIEVEMENT) { type = NavType.StringType }),
        ) { AchievementDetailScreen(onBack = back) }
        composable(Routes.ORDERS) {
            OrdersScreen(
                onBack = back,
                onOpenOrder = { navController.navigate(Routes.order(it)) },
                onOpenDraft = { navController.navigate(Routes.review(it)) },
                onOpenStudio = { navController.navigateToTopLevel(TopLevelDestination.Studio) },
            )
        }
        composable(
            Routes.ORDER_PATTERN,
            arguments = listOf(navArgument(Routes.ARG_ORDER_ID) { type = NavType.LongType }),
        ) {
            OrderDetailScreen(
                onBack = back,
                onOpenDesign = { id ->
                    navController.navigate(Routes.studio(designId = id)) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                    }
                },
            )
        }
        composable(
            Routes.REVIEW_PATTERN,
            arguments = listOf(navArgument(Routes.ARG_DESIGN_ID) { type = NavType.LongType }),
        ) { entry ->
            DesignReviewScreen(
                onBack = back,
                onEdit = {
                    val id = entry.arguments?.getLong(Routes.ARG_DESIGN_ID) ?: -1L
                    navController.navigate(Routes.studio(designId = id)) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                    }
                },
                // The review is replaced by the new request's tracking page.
                onSent = { orderId ->
                    navController.navigate(Routes.order(orderId)) {
                        popUpTo(Routes.REVIEW_PATTERN) { inclusive = true }
                    }
                },
            )
        }
        // Replaying the introduction from Profile. (The first-launch one is shown by MainActivity.)
        composable(Routes.ONBOARDING) { entry ->
            // Close only if still showing, so a double tap on "Get started" can't also close Profile.
            OnboardingScreen(onFinish = {
                if (navController.currentBackStackEntry?.id == entry.id) navController.popBackStack()
            })
        }
    }
}
