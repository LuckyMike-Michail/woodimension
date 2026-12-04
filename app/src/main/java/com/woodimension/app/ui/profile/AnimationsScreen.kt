package com.woodimension.app.ui.profile

import androidx.compose.foundation.layout.Row

import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.shape.CircleShape
import com.woodimension.app.ui.rememberScreenFade
import com.woodimension.app.ui.fadingContent
import com.woodimension.app.ui.fadingTopBar
import com.woodimension.app.ui.barColors
import com.woodimension.app.ui.paddingExceptTop
import com.woodimension.app.designsystem.component.CircleBackButton
import androidx.compose.ui.unit.Dp
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CallToAction
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.woodimension.app.data.model.LandscapeNavPosition
import com.woodimension.app.data.model.SidePillEnd
import androidx.compose.animation.AnimatedVisibility
import com.woodimension.app.data.model.NavBarStyle
import com.woodimension.app.data.model.PillAnimation
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.woodimension.app.designsystem.theme.LocalPillAnimation
import com.woodimension.app.ui.FloatingNavigationBar
import com.woodimension.app.ui.navigation.TopLevelDestination
import com.woodimension.app.designsystem.component.SectionHeader
import com.woodimension.app.designsystem.rememberWoodHaptics
import com.woodimension.app.designsystem.theme.LocalReducedMotion
import com.woodimension.app.ui.AppViewModelProvider
import androidx.compose.animation.core.Animatable as FloatAnimatable
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import com.woodimension.app.data.model.PageTransition
import com.woodimension.app.ui.motion.PageRole
import com.woodimension.app.ui.motion.pageLayer
import com.woodimension.app.ui.motion.pageLook
import com.woodimension.app.ui.motion.pageSpring
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Every pill animation and page transition, each playing a demo of itself on a loop. Tap one to use it.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun AnimationsScreen(
    onBack: () -> Unit,
    viewModel: ProfileViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val prefs = state.preferences
    val haptics = rememberWoodHaptics()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val fade = rememberScreenFade()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            Box(Modifier.fadingTopBar(fade)) {
                LargeTopAppBar(
                    colors = fade.barColors(),
                    title = { Text("Animations", fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 8.dp)) },
                    navigationIcon = { CircleBackButton(onBack) },
                    scrollBehavior = scrollBehavior,
                )
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().fadingContent(fade).paddingExceptTop(padding), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(top = padding.calculateTopPadding()),
            ) {
                Text(
                    "Each one plays by itself. Tap one to use it. Performance mode and Reduce motion keep their own quicker, calmer motion.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                )

                SettingsSectionHeader("Navigation bar")
                PillAnimation.entries.forEach { option ->
                    ChoiceCard(
                        title = option.label + if (option.ordinal >= PillAnimation.Liquid.ordinal) "  ·  new" else "",
                        description = option.description,
                        selected = prefs.pillAnimation == option,
                        onClick = { haptics.tick(); viewModel.setPillAnimation(option) },
                    ) { PillDemo(option, prefs.navLabels) }
                }

                SettingsSectionHeader("Page transitions")
                PageTransition.entries.forEach { option ->
                    ChoiceCard(
                        title = option.label + if (option.ordinal >= PageTransition.CardSwipe.ordinal) "  ·  new" else "",
                        description = option.description,
                        selected = prefs.pageTransition == option,
                        onClick = { haptics.tick(); viewModel.setPageTransition(option) },
                        sideBySide = true,
                    ) { PageDemo(option) }
                }
                Spacer(Modifier.height(32.dp))
            }
        }
    }
}

@Composable
private fun ChoiceCard(
    title: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit,
    sideBySide: Boolean = false,
    demo: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = if (selected) colors.secondaryContainer else colors.surfaceContainer),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .then(if (selected) Modifier.border(2.dp, colors.primary, RoundedCornerShape(12.dp)) else Modifier)
            .semantics { this.selected = selected },
    ) {
        val words: @Composable (Modifier) -> Unit = { modifier ->
            Column(modifier) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = selected, onClick = null)
                    Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 8.dp))
                }
                Text(description, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
            }
        }
        if (sideBySide) {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                demo()
                words(Modifier.padding(start = 14.dp).weight(1f))
            }
        } else {
            Column(Modifier.padding(12.dp)) {
                words(Modifier)
                demo()
            }
        }
    }
}

/** The real pill with this animation, switching tabs by itself every couple of seconds. */
@Composable
private fun PillDemo(animation: PillAnimation, showLabels: Boolean) {
    var selected by remember { mutableIntStateOf(0) }
    val reduced = LocalReducedMotion.current
    LaunchedEffect(animation, reduced) {
        if (reduced) return@LaunchedEffect
        val order = listOf(1, 2, 0, 2, 1, 0)
        var i = 0
        while (true) {
            delay(1900)
            selected = order[i % order.size]
            i++
        }
    }
    Box(Modifier.fillMaxWidth().padding(top = 36.dp, bottom = 4.dp), contentAlignment = Alignment.Center) {
        CompositionLocalProvider(LocalPillAnimation provides animation) {
            FloatingNavigationBar(
                currentIndex = selected,
                onNavigate = { selected = it.ordinal },
                showLabels = showLabels,
                preview = true,
                destinations = TopLevelDestination.entries.take(3),
            )
        }
    }
}

/** One move in a page demo: from one page to another, as a tab change (and which way) or a deeper screen / back. */
private data class DemoStep(val from: Int, val to: Int, val tab: Boolean, val forward: Boolean, val pop: Boolean)

/** Open a screen and go back, then switch to the tab on the right and back again. */
private val DemoSteps = listOf(
    DemoStep(from = 0, to = 1, tab = false, forward = true, pop = false),
    DemoStep(from = 1, to = 0, tab = false, forward = true, pop = true),
    DemoStep(from = 0, to = 2, tab = true, forward = true, pop = false),
    DemoStep(from = 2, to = 0, tab = true, forward = false, pop = false),
)

/**
 * A tiny phone that plays this transition over and over: opening a screen and going back, then switching tabs to
 * the right and back. A dot shows each tap (Expand grows from there).
 */
@Composable
private fun PageDemo(style: PageTransition) {
    val colors = MaterialTheme.colorScheme
    val reduced = LocalReducedMotion.current
    // Each page's visibility (0 hidden, 1 settled).
    val pages = remember { List(3) { FloatAnimatable(if (it == 0) 1f else 0f) } }
    var step by remember { mutableStateOf(DemoSteps[0]) }
    var moving by remember { mutableStateOf(false) }
    // The move about to happen, so the tap shows where that move starts.
    var upcoming by remember { mutableStateOf(DemoSteps[0]) }
    val tap = remember { FloatAnimatable(0f) }
    val origin = Offset(0.5f, 0.42f)
    LaunchedEffect(style, reduced) {
        pages.forEachIndexed { i, a -> a.snapTo(if (i == 0) 1f else 0f) }
        if (reduced) return@LaunchedEffect
        val spec = pageSpring(style)
        var i = 0
        while (true) {
            delay(900)
            val next = DemoSteps[i % DemoSteps.size]
            i++
            upcoming = next
            tap.snapTo(1f)
            launch { tap.animateTo(0f, androidx.compose.animation.core.tween(450)) }
            delay(180)
            step = next
            moving = true
            launch { pages[next.from].animateTo(0f, spec) }
            pages[next.to].animateTo(1f, spec)
            moving = false
            delay(500)
        }
    }
    fun lookOf(page: Int): com.woodimension.app.ui.motion.PageLook {
        val s = step
        val v = pages[page].value
        val entering = page == s.to
        if (page != s.from && page != s.to) return pageLook(PageTransition.Fade, PageRole.PopExit, 0f)
        val role = when {
            entering && s.pop -> PageRole.PopEnter
            entering -> PageRole.Enter
            s.pop -> PageRole.PopExit
            else -> PageRole.Exit
        }
        if (!entering && v <= 0.001f && !moving) return pageLook(PageTransition.Fade, PageRole.PopExit, 0f)
        return pageLook(style, role, v, origin, tab = s.tab, tabForward = s.forward)
    }
    Box(
        Modifier
            .width(92.dp)
            .aspectRatio(0.52f)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surfaceContainerLowest)
            .border(2.dp, colors.outlineVariant, RoundedCornerShape(14.dp)),
    ) {
        // Drawn in the nav host's order: going back, the page leaving is on top; otherwise the page arriving is.
        val s = step
        val top = if (s.pop) s.from else s.to
        (0 until 3).filter { it != top }.forEach { page -> DemoPage(Modifier.pageLayer { lookOf(page) }, kind = page) }
        DemoPage(Modifier.pageLayer { lookOf(top) }, kind = top)
        // The tap: on the card for a deeper screen, on the bar for a tab.
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = tap.value }) {
            Box(
                Modifier
                    .padding(
                        start = when {
                            upcoming.tab -> if (upcoming.forward) 40.dp else 26.dp
                            upcoming.pop -> 12.dp
                            else -> 38.dp
                        },
                        top = when {
                            upcoming.tab -> 152.dp
                            upcoming.pop -> 4.dp
                            else -> 66.dp
                        },
                    )
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(colors.primary.copy(alpha = 0.5f)),
            )
        }
    }
}

@Composable
private fun DemoPage(modifier: Modifier, kind: Int) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier
            .fillMaxSize()
            .background(
                when (kind) {
                    0 -> colors.surface
                    1 -> colors.surfaceContainerHigh
                    else -> colors.surfaceContainer
                },
            )
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.fillMaxWidth(0.6f).height(8.dp).clip(CircleShape).background(colors.onSurface.copy(alpha = 0.5f)))
        when (kind) {
            0 -> repeat(4) { i ->
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(22.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (i == 2) colors.primaryContainer else colors.surfaceContainerHighest),
                )
            }
            1 -> {
                Box(Modifier.fillMaxWidth().height(70.dp).clip(RoundedCornerShape(8.dp)).background(colors.primaryContainer))
                repeat(4) { Box(Modifier.fillMaxWidth(if (it % 2 == 0) 1f else 0.7f).height(7.dp).clip(CircleShape).background(colors.onSurface.copy(alpha = 0.25f))) }
            }
            else -> repeat(3) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(2) { Box(Modifier.weight(1f).height(30.dp).clip(RoundedCornerShape(6.dp)).background(colors.tertiaryContainer)) }
                }
            }
        }
        if (kind != 1) {
            // A little tab bar, so the tab changes read as tab changes.
            Spacer(Modifier.weight(1f))
            Row(
                Modifier.fillMaxWidth().height(14.dp).clip(CircleShape).background(colors.surfaceContainerHighest).padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(3) { i -> Box(Modifier.size(6.dp).clip(CircleShape).background(if ((kind == 0 && i == 0) || (kind == 2 && i == 1)) colors.primary else colors.onSurfaceVariant.copy(alpha = 0.5f))) }
            }
        }
    }
}
