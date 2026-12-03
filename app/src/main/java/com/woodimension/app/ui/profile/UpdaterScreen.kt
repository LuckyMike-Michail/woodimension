package com.woodimension.app.ui.profile

import androidx.compose.foundation.layout.width

import androidx.compose.foundation.layout.heightIn

import androidx.compose.foundation.layout.Row

import androidx.compose.ui.semantics.heading

import androidx.compose.ui.semantics.Role

import androidx.compose.material3.OutlinedButton

import androidx.compose.material3.RadioButton

import androidx.compose.foundation.selection.selectableGroup

import androidx.compose.foundation.selection.selectable

import com.woodimension.app.ui.rememberScreenFade
import com.woodimension.app.ui.fadingContent
import com.woodimension.app.ui.fadingTopBar
import com.woodimension.app.ui.barColors
import com.woodimension.app.ui.paddingExceptTop
import com.woodimension.app.designsystem.component.CircleBackButton
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.NewReleases
import com.woodimension.app.designsystem.component.ShapeShuffleIndicator
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.ui.semantics.contentDescription
import com.woodimension.app.designsystem.theme.isPerformanceMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.woodimension.app.data.content.isDemoBuild
import com.woodimension.app.data.update.AppVersion
import com.woodimension.app.data.update.UpdateConfig
import com.woodimension.app.designsystem.component.BrandMark
import com.woodimension.app.designsystem.component.ExpressiveButton
import com.woodimension.app.designsystem.component.ExpressiveButtonStyle
import com.woodimension.app.designsystem.component.Tag
import com.woodimension.app.designsystem.rememberWoodHaptics
import com.woodimension.app.designsystem.theme.LocalAmbientMotion
import com.woodimension.app.designsystem.theme.LocalReducedMotion
import com.woodimension.app.ui.AppViewModelProvider
import kotlin.math.PI
import kotlin.math.sin

/**
 * Profile › Updates › Check for updates. Shows the installed version and the latest one on
 * GitHub, with a squiggly line between them and the button that wiggles while it checks.
 */
@Composable
fun UpdaterScreen(
    onBack: () -> Unit,
    /** Opens the in-app screen listing what changed in the new version(s). */
    onOpenChanges: () -> Unit = {},
    viewModel: UpdaterViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptics = rememberWoodHaptics()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val status = state.status

    // A small celebration when an update turns up, and a confirming tick when up to date.
    LaunchedEffect(status) {
        when (status) {
            is UpdateStatus.Available -> haptics.confirm()
            is UpdateStatus.UpToDate -> haptics.tick()
            else -> Unit
        }
    }

    val fade = rememberScreenFade()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            Box(Modifier.fadingTopBar(fade)) {
                LargeTopAppBar(
                    colors = fade.barColors(),
                    title = { Text("Updates", fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 8.dp)) },
                    navigationIcon = {
                        CircleBackButton(onBack)
                    },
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
                    // Starts below the bar, but scrolls up under it.
                    .padding(top = padding.calculateTopPadding())
                    .padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Surface(
                    shape = RoundedCornerShape(36.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                ) {
                    Column(
                        Modifier.padding(horizontal = 24.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        BrandMark(size = 64.dp)
                        Spacer(Modifier.height(16.dp))
                        Text(
                            "You have",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            AppVersion.clean(state.installed).ifBlank { "—" },
                            style = MaterialTheme.typography.displayMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        if (isDemoBuild) {
                            Spacer(Modifier.height(4.dp))
                            Tag("Demo build")
                        }

                        // The squiggle between the version and the button.
                        Squiggle(
                            status = status,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 20.dp),
                        )

                        StatusText(status)
                        Spacer(Modifier.height(20.dp))

                        if (status is UpdateStatus.Available) {
                            ExpressiveButton(
                                text = "Download ${status.latest.version}",
                                onClick = {
                                    haptics.click()
                                    context.openLink(status.latest.apkUrl ?: status.latest.pageUrl)
                                },
                                icon = Icons.Rounded.Download,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(Modifier.height(8.dp))
                            ExpressiveButton(
                                text = "What's new in ${status.latest.version}",
                                onClick = onOpenChanges,
                                icon = Icons.Rounded.NewReleases,
                                style = ExpressiveButtonStyle.Tonal,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(Modifier.height(4.dp))
                            TextButton(onClick = {
                                haptics.click()
                                viewModel.check()
                            }) { Text("Check again") }
                        } else {
                            val checking = status is UpdateStatus.Checking
                            ExpressiveButton(
                                text = if (checking) "Checking…" else "Check for updates",
                                onClick = {
                                    // Stays fully coloured while checking (so the shapes show
                                    // clearly), but a second tap then does nothing.
                                    if (!checking) {
                                        haptics.click()
                                        viewModel.check()
                                    }
                                },
                                // All 35 expressive shapes morphing into each other in a round,
                                // theme-coloured highlight while checking; a still shape otherwise.
                                leading = { ShapeShuffleIndicator(active = checking) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .semantics { if (checking) stateDescription = "Checking for updates" },
                            )
                            Spacer(Modifier.height(4.dp))
                            TextButton(onClick = { context.openLink(UpdateConfig.RELEASES_PAGE) }) {
                                Text("See all releases")
                            }
                        }
                    }
                }

                UpdateRemindersCard(viewModel, Modifier.fillMaxWidth().padding(top = 16.dp))

                Text(
                    buildString {
                        append("Updates come from Woodimension's page on GitHub. The app only connects when you open ")
                        append("this screen or tap Check for updates (or once a day if you turn on update reminders), and sends nothing about you. Downloading opens ")
                        append("your browser, and Android asks before installing.")
                        if (isDemoBuild) append(" As this is the demo build, updates download the demo version.")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 20.dp),
                )
            }
        }
    }
}

/** One line under the squiggle saying what the check found. Announced to screen readers. */
@Composable
private fun StatusText(status: UpdateStatus) {
    AnimatedContent(
        targetState = status,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "updateStatus",
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    ) { s ->
        val (text, emphasis) = when (s) {
            UpdateStatus.Checking -> "Checking GitHub for updates…" to false
            is UpdateStatus.UpToDate -> "You're up to date. The latest version is ${s.latest.version}." to false
            is UpdateStatus.Available -> "Version ${s.latest.version} is available!" to true
            is UpdateStatus.Failed -> s.message to false
        }
        Text(
            text,
            style = if (emphasis) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyLarge,
            fontWeight = if (emphasis) FontWeight.Bold else null,
            color = when (s) {
                is UpdateStatus.Available -> MaterialTheme.colorScheme.primary
                is UpdateStatus.Failed -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.onSurface
            },
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * The same wavy progress line as the welcome tour, between the version and the button.
 *
 * - Checking: it slides along, most of the way across, while GitHub is asked.
 * - Done: it slides to the end (0.65 s, easing in and out, as between tour steps) and stays
 *   full and wavy: the error colour if the check failed, the usual colour otherwise.
 * - Reduce motion or Performance mode: the plain line, as in the tour, and changes are instant
 *   with Reduce motion.
 */
@Composable
private fun Squiggle(status: UpdateStatus, modifier: Modifier = Modifier) {
    val reduced = LocalReducedMotion.current
    val checking = status is UpdateStatus.Checking
    val progress = remember { Animatable(if (checking) 0f else 1f) }
    LaunchedEffect(checking, reduced) {
        if (reduced) {
            progress.snapTo(1f)
        } else if (checking) {
            // A new check starts from the beginning and eases most of the way across. Just
            // above 0, because at exactly 0 the line goes flat and takes a moment to wave again.
            progress.snapTo(0.02f)
            progress.animateTo(0.85f, tween(CheckingSlideMillis, easing = FastOutSlowInEasing))
        } else {
            progress.animateTo(1f, tween(ProgressSlideMillis, easing = FastOutSlowInEasing))
        }
    }

    val colors = MaterialTheme.colorScheme
    val indicatorColor = if (status is UpdateStatus.Failed) colors.error else ProgressIndicatorDefaults.linearColor
    val description = when (status) {
        UpdateStatus.Checking -> "Checking for updates"
        is UpdateStatus.Failed -> "Check didn't finish"
        else -> "Check finished"
    }
    val lineModifier = modifier.semantics { contentDescription = description }
    if (reduced || isPerformanceMode) {
        LinearProgressIndicator(progress = { progress.value }, modifier = lineModifier, color = indicatorColor)
    } else {
        LinearWavyProgressIndicator(
            progress = { progress.value },
            modifier = lineModifier,
            color = indicatorColor,
            // Stays wavy when full (by default it flattens at the end), so it reads as a squiggle.
            amplitude = { p -> if (p <= 0f) 0f else 1f },
        )
    }
}

/** Same slide as between welcome tour steps. */
private const val ProgressSlideMillis = 650

/** How long the line takes to ease most of the way across while a check runs. */
private const val CheckingSlideMillis = 1_400

/** Opens a link in the browser (or whichever app handles it). */
internal fun Context.openLink(url: String) {
    val uri = runCatching { Uri.parse(url) }.getOrNull()
    if (uri?.scheme != "https" || uri.host != "github.com" || uri.userInfo != null || uri.query != null || uri.fragment != null) return
    try {
        startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: ActivityNotFoundException) {
        // No browser installed: nothing sensible to open it with.
    }
}

/** Update reminders: Off (default), 1 day or 1 week after a new version is published on GitHub. */
@Composable
private fun UpdateRemindersCard(viewModel: UpdaterViewModel, modifier: Modifier = Modifier) {
    val choice by viewModel.reminder.collectAsStateWithLifecycle()
    val sample by viewModel.sampleShown.collectAsStateWithLifecycle()
    val haptics = rememberWoodHaptics()
    Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = modifier) {
        Column(Modifier.padding(20.dp).selectableGroup()) {
            Text("Update reminders", style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            Text(
                "A notification when a new version has been out for a while. Checked at most once a day, only on a network connection.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            com.woodimension.app.data.update.UpdateReminder.entries.forEach { option ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .selectable(selected = choice == option, role = Role.RadioButton, onClick = {
                            haptics.tick()
                            viewModel.chooseReminder(option)
                        }),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = choice == option, onClick = null)
                    Spacer(Modifier.width(12.dp))
                    Text(option.label, style = MaterialTheme.typography.bodyLarge)
                }
            }
            if (choice != com.woodimension.app.data.update.UpdateReminder.Off) {
                Text(
                    "Uses the App updates kind in Settings › Notifications (switched on with this). You get one reminder per version.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (isDemoBuild) {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { haptics.click(); viewModel.sendSampleReminder() }) { Text("Send a sample reminder now") }
                sample?.let {
                    Text(
                        if (it) "Sample sent: look in your notifications." else "Couldn't show it: allow notifications for Woodimension in Settings › Notifications.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
