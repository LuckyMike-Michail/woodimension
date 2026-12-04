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
                        title = option.label + if (option.ordinal >= PageTransition.BookFlip.ordinal) "  ·  new" else "",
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

/**
 * A tiny phone that opens a screen and goes back, over and over, with this transition. A dot shows the tap that
 * opens it (Expand grows from there).
 */
@Composable
private fun PageDemo(style: PageTransition) {
    val colors = MaterialTheme.colorScheme
    val reduced = LocalReducedMotion.current
    val pageA = remember { FloatAnimatable(1f) }
    val pageB = remember { FloatAnimatable(0f) }
    var forward by remember { mutableStateOf(true) }
    val tap = remember { FloatAnimatable(0f) }
    val origin = Offset(0.5f, 0.42f)
    LaunchedEffect(style, reduced) {
        pageA.snapTo(1f); pageB.snapTo(0f); forward = true
        if (reduced) return@LaunchedEffect
        val spec = pageSpring(style)
        while (true) {
            delay(900)
            // The tap.
            tap.snapTo(1f)
            launch { tap.animateTo(0f, androidx.compose.animation.core.tween(450)) }
            delay(180)
            forward = true
            launch { pageA.animateTo(0f, spec) }
            pageB.animateTo(1f, spec)
            delay(1300)
            forward = false
            launch { pageB.animateTo(0f, spec) }
            pageA.animateTo(1f, spec)
        }
    }
    Box(
        Modifier
            .width(92.dp)
            .aspectRatio(0.52f)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surfaceContainerLowest)
            .border(2.dp, colors.outlineVariant, RoundedCornerShape(14.dp)),
    ) {
        // Page A: a list, with the card that gets tapped.
        DemoPage(
            Modifier.pageLayer { pageLook(style, if (forward) PageRole.Exit else PageRole.PopEnter, pageA.value, origin) },
            list = true,
        )
        // Page B: the screen that opens, always drawn on top.
        DemoPage(
            Modifier.pageLayer {
                val v = pageB.value
                if (v <= 0.001f && !pageB.isRunning) pageLook(PageTransition.Fade, PageRole.PopExit, 0f)
                else pageLook(style, if (forward) PageRole.Enter else PageRole.PopExit, v, origin)
            },
            list = false,
        )
        // The tap.
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = tap.value },
            contentAlignment = Alignment.TopStart,
        ) {
            Box(
                Modifier
                    .padding(start = 38.dp, top = 66.dp)
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(colors.primary.copy(alpha = 0.5f)),
            )
        }
    }
}

@Composable
private fun DemoPage(modifier: Modifier, list: Boolean) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier
            .fillMaxSize()
            .background(if (list) colors.surface else colors.surfaceContainerHigh)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.fillMaxWidth(0.6f).height(8.dp).clip(CircleShape).background(colors.onSurface.copy(alpha = 0.5f)))
        if (list) {
            repeat(5) { i ->
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(22.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (i == 2) colors.primaryContainer else colors.surfaceContainerHighest),
                )
            }
        } else {
            Box(Modifier.fillMaxWidth().height(70.dp).clip(RoundedCornerShape(8.dp)).background(colors.primaryContainer))
            repeat(4) { Box(Modifier.fillMaxWidth(if (it % 2 == 0) 1f else 0.7f).height(7.dp).clip(CircleShape).background(colors.onSurface.copy(alpha = 0.25f))) }
        }
    }
}
