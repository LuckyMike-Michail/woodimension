package com.woodimension.app.ui

import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.slideInHorizontally
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.animation.slideOutHorizontally
import com.woodimension.app.data.model.LandscapeNavPosition
import com.woodimension.app.data.model.SidePillEnd
import com.woodimension.app.data.model.NavBarStyle
import androidx.compose.animation.core.spring
import androidx.compose.ui.unit.IntOffset
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.background
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.woodimension.app.data.model.AchievementDefinition
import com.woodimension.app.designsystem.component.AchievementBadge
import com.woodimension.app.designsystem.component.BrandMark
import com.woodimension.app.designsystem.rememberWoodHaptics
import com.woodimension.app.designsystem.theme.WoodMotion
import com.woodimension.app.ui.navigation.TopLevelDestination
import com.woodimension.app.ui.navigation.WoodimensionNavHost
import com.woodimension.app.ui.navigation.isTopLevel
import com.woodimension.app.ui.navigation.navigateToTopLevel
import kotlinx.coroutines.delay
import com.woodimension.app.designsystem.theme.LocalAmbientMotion
import com.woodimension.app.designsystem.component.noteTouches
import com.woodimension.app.designsystem.component.rememberIdleTracker
import com.woodimension.app.designsystem.theme.isPerformanceMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

/** Where the navigation sits around the screens. */
private enum class NavLayout {
    /** Material rail at the side (tablets, or a phone sideways with the classic style). */
    Rail,
    /** Floating pill standing upright beside the camera (phone sideways, pill style). */
    SidePill,
    /** Floating pill over the bottom of the screens. */
    Pill,
    /** Full-width classic bar below the screens. */
    Classic,
}

/** Root composable: adaptive navigation (bottom bar or rail), nav host and achievement toasts. */
@Composable
fun WoodimensionApp(
    unlockEvents: Flow<AchievementDefinition>,
    /** A screen to open, from a tapped notification (e.g. "owned/3"). */
    openRoute: String? = null,
    onRouteOpened: () -> Unit = {},
    navBarStyle: NavBarStyle = NavBarStyle.Classic,
    landscapeNavPosition: LandscapeNavPosition = LandscapeNavPosition.Bottom,
    sidePillEnd: SidePillEnd = SidePillEnd.Top,
    showLabels: Boolean = true,
    /** Swipe sideways between tabs (Appearance › Navigation bar). */
    swipeTabs: Boolean = false,
    /** Experimental: content blurs and fades into the tab title bar. */
    fadingBars: Boolean = false,
) {
    val floatingNavBar = navBarStyle == NavBarStyle.Pill
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    // During a swipe between tabs the bar stays on the tab you started from until you let go.
    val currentDestination = com.woodimension.app.ui.motion.TabSwipe.held ?: backStackEntry?.destination
    LaunchedEffect(openRoute) {
        val route = openRoute ?: return@LaunchedEffect
        // On a cold start (a tapped tag or notification opening the app) the screens aren't set up yet:
        // wait for the first one, or the request would be dropped.
        navController.currentBackStackEntryFlow.first()
        runCatching { navController.navigate(route) }
        onRouteOpened()
    }
    val showNavigation = currentDestination == null || TopLevelDestination.entries.any { currentDestination.isTopLevel(it) }
    val haptics = rememberWoodHaptics()
    // The collector below lives for the whole session; read the latest haptics so the
    // Haptic feedback setting applies immediately.
    val currentHaptics by rememberUpdatedState(haptics)

    var toast by remember { mutableStateOf<AchievementDefinition?>(null) }
    var toastVisible by remember { mutableStateOf(false) }
    LaunchedEffect(unlockEvents) {
        unlockEvents.collect { definition ->
            toast = definition
            toastVisible = true
            currentHaptics.confirm()
            delay(3_500)
            toastVisible = false
            delay(500)
        }
    }

    val onNavigate: (TopLevelDestination) -> Unit = { destination ->
        haptics.tick()
        navController.navigateToTopLevel(destination)
    }

    // Decorative endless animations pause after a while without touches (see LocalAmbientMotion).
    val idle = rememberIdleTracker()

    // Performance mode keeps the decorative loops (turning logo and shapes) still all the time.
    CompositionLocalProvider(LocalAmbientMotion provides (idle.active && !isPerformanceMode)) {
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            // The screen's colour behind everything, so the strip beside a side pill (or rail)
            // matches the pages instead of showing the window behind as a square block.
            .background(MaterialTheme.colorScheme.background)
            // Notes every touch anywhere in the app without taking it away from what's underneath.
            .noteTouches(idle),
    ) {
        // A genuinely large screen (tablet, unfolded foldable, interactive board). A phone turned sideways is wide
        // but short, so it isn't one: it keeps the bottom bar / floating pill instead of a rail whose logo and
        // icons get squeezed.
        val largeScreen = maxWidth >= 600.dp && maxHeight >= 480.dp
        // Large screens with the Classic style use the side rail. With the floating pill chosen they follow the
        // Appearance › Navigation bar choices like a phone does (previously the rail ignored them).
        val useRail = largeScreen && !floatingNavBar
        // Wider than tall, with "Side" chosen in Appearance › Navigation bar (a phone turned sideways, or a
        // large screen in landscape with the floating pill).
        val phoneSide = !useRail && maxWidth > maxHeight && landscapeNavPosition == LandscapeNavPosition.Side
        // The side bar sits at the end you chose: Top follows the camera (left when turned left, right when turned
        // right), Bottom takes the other end. The classic rail on a large screen stays on the left.
        val cameraOnRight = if (phoneSide) rememberSidePillOnRight() else false
        val sideOnRight = phoneSide && (cameraOnRight != (sidePillEnd == SidePillEnd.Bottom))
        val layout = when {
            useRail || (phoneSide && !floatingNavBar) -> NavLayout.Rail
            phoneSide -> NavLayout.SidePill
            floatingNavBar -> NavLayout.Pill
            else -> NavLayout.Classic
        }

        // The screens (the NavHost) are always built from this one place, whichever bar is
        // showing. Switching bar style or rotating the phone only moves the bar and changes the
        // screens' padding; the screens themselves (scroll positions, typed text, the current
        // page) are kept. Previously each layout built its own NavHost, so a switch rebuilt them.
        val density = LocalDensity.current
        var railWidth by remember { mutableStateOf(0.dp) }
        var classicBarHeight by remember { mutableStateOf(0.dp) }
        // Side pill: screens move aside while it shows, and use the full width on deeper screens.
        // Set by the side pill itself (it depends on the longest tab name and the text size).
        var sidePillWidth by remember { mutableStateOf(150.dp) }
        val sideInset by animateDpAsState(
            if (layout == NavLayout.SidePill && showNavigation) sidePillSpace(sidePillWidth) else 0.dp,
            spring(stiffness = Spring.StiffnessMediumLow),
            label = "sidePillInset",
        )
        val cutoutInsets = rememberDisplayCutout()
        val contentPadding = when (layout) {
            NavLayout.Rail -> Modifier.padding(
                start = if (sideOnRight) 0.dp else railWidth,
                end = if (sideOnRight) railWidth else 0.dp,
            )
            // The camera cutout and system navigation on the pill's side are handled here, once,
            // so screens don't add that space a second time.
            NavLayout.SidePill -> Modifier
                .windowInsetsPadding(
                    cutoutInsets
                        .union(WindowInsets.navigationBars)
                        .only(if (sideOnRight) WindowInsetsSides.Right else WindowInsetsSides.Left),
                )
                // No padding for the pill itself: screens run full width and slide under it
                // (see SideBarInset), so their content isn't cut off in a line beside it.
            // The pill floats over the screens; tab screens leave room via LocalBottomBarInset.
            NavLayout.Pill -> Modifier
            // The classic bar (which includes the system navigation area) sits below the screens.
            NavLayout.Classic -> Modifier
                .padding(bottom = classicBarHeight)
                .consumeWindowInsets(PaddingValues(bottom = classicBarHeight))
        }

        Box(
            Modifier
                .fillMaxSize()
                // Remembers where you last touched (without taking the touch), so the Expand page transition
                // grows the next screen out of that spot, the pill's tabs included.
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                            event.changes.firstOrNull { it.pressed && !it.previousPressed }?.let { down ->
                                if (size.width > 0 && size.height > 0) {
                                    com.woodimension.app.ui.motion.PageMotionState.touch =
                                        androidx.compose.ui.geometry.Offset(down.position.x / size.width, down.position.y / size.height)
                                }
                            }
                        }
                    }
                },
        ) {
            CompositionLocalProvider(
                LocalBottomBarInset provides if (layout == NavLayout.Pill) floatingBarSpace(showLabels) else 0.dp,
            ) {
                val sideBarInset = if (layout == NavLayout.SidePill) {
                    SideBarInset(start = if (sideOnRight) 0.dp else sideInset, end = if (sideOnRight) sideInset else 0.dp)
                } else SideBarInset()
                CompositionLocalProvider(LocalFadingBars provides fadingBars, LocalSideBarInset provides sideBarInset) {
                    WoodimensionNavHost(navController, Modifier.fillMaxSize().then(contentPadding), fadingBars = fadingBars, swipeTabs = swipeTabs)
                }
            }

            when (layout) {
                NavLayout.Rail -> Box(
                    Modifier
                        .align(if (sideOnRight) Alignment.CenterEnd else Alignment.CenterStart)
                        .fillMaxHeight()
                        .onSizeChanged { railWidth = with(density) { it.width.toDp() } },
                ) {
                    AnimatedVisibility(
                        visible = showNavigation,
                        enter = expandHorizontally() + fadeIn(),
                        exit = shrinkHorizontally() + fadeOut(),
                    ) {
                        // No logo on a phone: the screen is too short for it and the icons.
                        WoodNavigationRail(currentDestination, onNavigate, showBrand = largeScreen, showLabels = showLabels)
                    }
                }
                NavLayout.SidePill -> AnimatedVisibility(
                    visible = showNavigation,
                    enter = slideInHorizontally(pillBounce) { if (sideOnRight) it else -it } + fadeIn(),
                    exit = slideOutHorizontally { if (sideOnRight) it else -it } + fadeOut(),
                    modifier = Modifier.align(if (sideOnRight) Alignment.CenterEnd else Alignment.CenterStart),
                ) {
                    FloatingSideNavigationBar(currentDestination, onNavigate, onRight = sideOnRight, showLabels = showLabels, onWidthChanged = { sidePillWidth = it })
                }
                NavLayout.Pill -> AnimatedVisibility(
                    visible = showNavigation,
                    // Springs back up with a slight bounce when you return to a tab.
                    enter = slideInVertically(pillBounce) { it } + fadeIn(),
                    exit = slideOutVertically { it } + fadeOut(),
                    modifier = Modifier.align(Alignment.BottomCenter),
                ) {
                    FloatingNavigationBar(currentDestination, onNavigate, showLabels = showLabels)
                }
                NavLayout.Classic -> Box(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        // 0 once the bar has slid away on a deeper screen.
                        .onSizeChanged { classicBarHeight = with(density) { it.height.toDp() } },
                ) {
                    AnimatedVisibility(
                        visible = showNavigation,
                        enter = slideInVertically { it } + fadeIn(),
                        exit = slideOutVertically { it } + fadeOut(),
                    ) {
                        ClassicNavigationBar(currentDestination, onNavigate, showLabels = showLabels)
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = toastVisible,
            enter = slideInVertically(WoodMotion.spatial()) { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 12.dp, start = 16.dp, end = 16.dp),
        ) {
            toast?.let { AchievementToast(it) }
        }
        // The guided tour, above everything (the navigation pill included).
        com.woodimension.app.ui.guide.AppTourOverlay()
    }
    }
}

@Composable
private fun AnimatedNavIcon(destination: TopLevelDestination, selected: Boolean, describe: Boolean = false) {
    val scale by animateFloatAsState(if (selected) 1.12f else 1f, WoodMotion.spatial(), label = "navIconScale")
    Crossfade(targetState = selected, label = "navIcon") { isSelected ->
        Icon(
            if (isSelected) destination.selectedIcon else destination.unselectedIcon,
            contentDescription = if (describe) destination.label else null,
            modifier = Modifier.graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        )
    }
}

private val pillBounce = spring(
    dampingRatio = 0.6f,
    stiffness = Spring.StiffnessMediumLow,
    visibilityThreshold = IntOffset.VisibilityThreshold,
)

@Composable
private fun WoodNavigationRail(
    currentDestination: NavDestination?,
    onNavigate: (TopLevelDestination) -> Unit,
    showBrand: Boolean = true,
    showLabels: Boolean = true,
) {
    NavigationRail(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        header = if (showBrand) {
            { BrandMark(size = 44.dp, modifier = Modifier.padding(vertical = 12.dp)) }
        } else {
            null
        },
    ) {
        Spacer(Modifier.weight(1f))
        TopLevelDestination.entries.forEach { destination ->
            val selected = currentDestination.isTopLevel(destination)
            NavigationRailItem(
                selected = selected,
                onClick = { if (!selected) onNavigate(destination) },
                // With labels hidden, the icon itself carries the tab name for screen readers.
                icon = { AnimatedNavIcon(destination, selected, describe = !showLabels) },
                label = if (showLabels) { { Text(destination.label) } } else null,
                alwaysShowLabel = showLabels,
                modifier = com.woodimension.app.ui.guide.tourTargetModifier(destination.label),
            )
        }
        Spacer(Modifier.weight(1f))
    }
}

@Composable
private fun AchievementToast(definition: AchievementDefinition) {
    Surface(
        shape = RoundedCornerShape(32.dp),
        color = MaterialTheme.colorScheme.inverseSurface,
        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
        shadowElevation = 8.dp,
        modifier = Modifier
            .widthIn(max = 480.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Row(Modifier.padding(start = 10.dp, end = 24.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            AchievementBadge(definition, unlocked = true, size = 52.dp, animateEntrance = true)
            Spacer(Modifier.width(14.dp))
            Column {
                Text("Achievement unlocked", style = MaterialTheme.typography.labelMedium)
                Text(definition.title, style = MaterialTheme.typography.titleMedium)
                Text(definition.description, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

