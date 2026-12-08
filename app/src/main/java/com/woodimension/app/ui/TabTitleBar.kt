package com.woodimension.app.ui

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.woodimension.app.designsystem.theme.LocalReducedMotion
import com.woodimension.app.designsystem.theme.NavMotion
import com.woodimension.app.designsystem.theme.isPerformanceMode
import com.woodimension.app.ui.navigation.Routes
import com.woodimension.app.ui.navigation.TopLevelDestination
import com.woodimension.app.ui.navigation.topLevelRoutes

/** Height of the tab title bar, below the status bar. */
val TabTitleBarHeight: Dp = 64.dp

/** What one tab shows in the title bar. Written by [TabTitle], read by [TabTitleBar]. */
@Stable
class TabBarContent {
    var title by mutableStateOf("")
    var subtitle by mutableStateOf<String?>(null)
    var leading by mutableStateOf<(@Composable () -> Unit)?>(null)
    var actions by mutableStateOf<(@Composable RowScope.() -> Unit)?>(null)
}

/** Title bar content for each tab, keyed by the tab's route. */
@Stable
class TabTitleBarState {
    // A plain map of state holders: creating a holder never writes snapshot state.
    private val entries = HashMap<String, TabBarContent>()
    fun entry(route: String): TabBarContent = entries.getOrPut(route) { TabBarContent() }
}

val LocalTabTitleBar = staticCompositionLocalOf<TabTitleBarState?> { null }

/**
 * Called by a tab screen to set what the shared title bar shows while that tab is open.
 * Icons in [leading] and [actions] belong to this tab only, so they crossfade with the title
 * when you switch tabs instead of popping in.
 */
@Composable
fun TabTitle(
    destination: TopLevelDestination,
    title: String,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
) {
    val state = LocalTabTitleBar.current ?: return
    val entry = remember(state, destination) { state.entry(destination.route) }
    SideEffect {
        entry.title = title
        entry.subtitle = subtitle
        entry.leading = leading
        entry.actions = actions
    }
    // Cleared when the tab's screen goes away, so returning to it never flashes an old title.
    DisposableEffect(entry) {
        onDispose {
            entry.title = ""
            entry.subtitle = null
            entry.leading = null
            entry.actions = null
        }
    }
}

/** Remembers the last tab, so the bar keeps showing it while it fades out on a deeper screen. */
private class LastTab(var route: String)

/**
 * The title bar above the five tabs. It doesn't move when the pages slide: on a tab switch
 * the old title (and that tab's icons) fades out while the new one fades in at the same spot,
 * with a small vertical drift, a slight scale and a soft blur as they cross. The title is
 * centred, but never runs under the icons: it shrinks a little, then ellipsizes.
 */
@Composable
internal fun TabTitleBar(
    currentRoute: String?,
    state: TabTitleBarState,
    modifier: Modifier = Modifier,
    /** The recorded pages, when the experimental fading bar is on (see FadingTitleBar.kt). */
    pages: GraphicsLayer? = null,
) {
    val isTab = currentRoute != null && currentRoute in topLevelRoutes
    val last = remember { LastTab(Routes.HOME) }
    if (isTab) last.route = currentRoute!!
    val shownRoute = last.route

    val reduced = LocalReducedMotion.current
    val performance = isPerformanceMode
    val offsetPx = with(LocalDensity.current) { NavMotion.TitleOffset.roundToPx() }
    // Reduce motion: plain crossfade. Performance mode: quick plain crossfade, no blur.
    val style = when {
        reduced -> TitleCrossfade.Reduced
        performance -> TitleCrossfade.Snappy
        else -> TitleCrossfade.Full
    }

    AnimatedVisibility(
        visible = isTab,
        enter = fadeIn(if (reduced) NavMotion.reducedFade else NavMotion.titleFade),
        exit = fadeOut(if (reduced) NavMotion.reducedFade else NavMotion.pageFadeOut),
        modifier = modifier,
    ) {
        // Opaque, so page content slides and scrolls underneath it. With the experimental fading
        // bar, content instead blurs and fades into its lower half.
        val background = MaterialTheme.colorScheme.background
        Surface(
            color = if (pages != null) Color.Transparent else background,
            // Set always: a see-through bar would otherwise give its icons and titles plain black (unreadable in dark mode).
            contentColor = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier
                .fillMaxWidth()
                .then(if (pages != null) Modifier.fadingBarBackground(pages, background, blur = !performance) else Modifier),
        ) {
            Box(
                Modifier
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                    .fillMaxWidth()
                    .height(TabTitleBarHeight)
                    .padding(start = 4.dp + LocalSideBarInset.current.start, end = 4.dp + LocalSideBarInset.current.end),
            ) {
                AnimatedContent(
                    targetState = shownRoute,
                    transitionSpec = { titleTransform(style, offsetPx) },
                    contentAlignment = Alignment.Center,
                    label = "tabTitleBar",
                    modifier = Modifier.fillMaxSize(),
                ) { route ->
                    TitleBarRow(
                        entry = state.entry(route),
                        style = style,
                        offsetPx = offsetPx,
                        modifier = Modifier.fillMaxSize().then(crossBlur(enabled = style == TitleCrossfade.Full)),
                    )
                }
            }
        }
    }
}

/** How titles cross: the full effect, a quick plain fade (Performance) or a plain fade (Reduce motion). */
private enum class TitleCrossfade { Full, Snappy, Reduced }

/** Fade, a few dp of vertical drift and a slight scale; plain crossfades for the lighter styles. */
private fun titleTransform(style: TitleCrossfade, offsetPx: Int): ContentTransform {
    if (style == TitleCrossfade.Reduced) {
        return ContentTransform(fadeIn(NavMotion.reducedFade), fadeOut(NavMotion.reducedFade), sizeTransform = null)
    }
    if (style == TitleCrossfade.Snappy) {
        return ContentTransform(fadeIn(NavMotion.snappyTitleFade), fadeOut(NavMotion.snappyTitleFade), sizeTransform = null)
    }
    val enter = fadeIn(NavMotion.titleFade) +
        slideInVertically(NavMotion.titleOffset) { offsetPx } +
        scaleIn(NavMotion.titleScale, initialScale = NavMotion.TitleScale)
    val exit = fadeOut(NavMotion.titleFade) +
        slideOutVertically(NavMotion.titleOffset) { -offsetPx } +
        scaleOut(NavMotion.titleScale, targetScale = NavMotion.TitleScale)
    // No size animation: both titles stay centred on the same spot.
    return ContentTransform(enter, exit, sizeTransform = null)
}

/** A soft blur while content crosses in or out (Android 12+; skipped elsewhere). */
@Composable
private fun AnimatedVisibilityScope.crossBlur(enabled: Boolean): Modifier {
    if (!enabled || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return Modifier
    val radiusPx = with(LocalDensity.current) { NavMotion.TitleBlur.toPx() }
    val blur by transition.animateFloat(transitionSpec = { NavMotion.titleFade }, label = "titleBlur") {
        if (it == EnterExitState.Visible) 0f else radiusPx
    }
    // Read inside the layer block, so the blur only redraws (no recomposition or relayout).
    return Modifier.graphicsLayer {
        val r = blur
        renderEffect = if (r > 0.5f) BlurEffect(r, r, TileMode.Decal) else null
    }
}

/**
 * Leading icon at the start, actions at the end, title centred between them. The title gets
 * the same clearance on both sides (the wider of the two), so it stays centred without ever
 * overlapping an icon.
 */
@Composable
private fun TitleBarRow(entry: TabBarContent, style: TitleCrossfade, offsetPx: Int, modifier: Modifier = Modifier) {
    Layout(
        content = {
            Box(contentAlignment = Alignment.Center) { entry.leading?.invoke() }
            Row(verticalAlignment = Alignment.CenterVertically) { entry.actions?.invoke(this) }
            TitleText(entry, style, offsetPx)
        },
        modifier = modifier,
    ) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val leading = measurables[0].measure(loose)
        val actions = measurables[1].measure(loose)
        val side = maxOf(leading.width, actions.width, 12.dp.roundToPx()) + 8.dp.roundToPx()
        val title = measurables[2].measure(loose.copy(maxWidth = (constraints.maxWidth - 2 * side).coerceAtLeast(0)))
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        layout(width, height) {
            leading.place(0, (height - leading.height) / 2)
            actions.place(width - actions.width, (height - actions.height) / 2)
            title.place((width - title.width) / 2, (height - title.height) / 2)
        }
    }
}

@Composable
private fun TitleText(entry: TabBarContent, style: TitleCrossfade, offsetPx: Int) {
    val colors = MaterialTheme.colorScheme
    val titleStyle = MaterialTheme.typography.titleLarge.copy(color = colors.onSurface, textAlign = TextAlign.Center)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        // Same tab, new title (Home's greeting turning into the app name): the same crossfade.
        AnimatedContent(
            targetState = entry.title,
            transitionSpec = {
                // A tab registering its title for the first time just appears; the bar-level
                // crossfade is already fading it in.
                if (initialState.isEmpty() || targetState.isEmpty()) {
                    ContentTransform(EnterTransition.None, ExitTransition.None, sizeTransform = null)
                } else {
                    titleTransform(style, offsetPx)
                }
            },
            contentAlignment = Alignment.Center,
            label = "tabTitle",
        ) { text ->
            BasicText(
                text = text,
                style = titleStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                // Shrinks slightly for long titles before it ellipsizes.
                autoSize = TextAutoSize.StepBased(minFontSize = 16.sp, maxFontSize = titleStyle.fontSize),
                modifier = Modifier
                    .semantics { heading() }
                    .then(crossBlur(enabled = style == TitleCrossfade.Full)),
            )
        }
        entry.subtitle?.let {
            Text(
                it,
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
