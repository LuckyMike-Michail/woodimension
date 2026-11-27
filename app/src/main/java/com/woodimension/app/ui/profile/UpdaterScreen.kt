package com.woodimension.app.ui.profile

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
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
import androidx.core.net.toUri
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

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text("Updates", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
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
                                .height(48.dp)
                                .padding(vertical = 8.dp),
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
                                onClick = { context.openLink(status.latest.pageUrl) },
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

                Text(
                    buildString {
                        append("Updates come from Woodimension's page on GitHub. The app only connects when you open ")
                        append("this screen or tap Check for updates, and sends nothing about you. Downloading opens ")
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
 * A squiggly line. It ripples along quickly while checking, drifts gently while you're using
 * the screen, grows bolder in the accent colour when an update is found, and lies still when
 * the app is resting, with Reduce motion, or in Performance mode.
 */
@Composable
private fun Squiggle(status: UpdateStatus, modifier: Modifier = Modifier) {
    val reduced = LocalReducedMotion.current
    val ambient = LocalAmbientMotion.current // false when idle or in Performance mode
    val checking = status is UpdateStatus.Checking
    val colors = MaterialTheme.colorScheme

    val amplitude by animateFloatAsState(
        when (status) {
            is UpdateStatus.Available -> 1f
            is UpdateStatus.Failed -> 0.35f
            else -> 0.7f
        },
        label = "squiggleAmplitude",
    )
    val color by animateColorAsState(
        when (status) {
            is UpdateStatus.Available -> colors.primary
            is UpdateStatus.Failed -> colors.outline
            else -> colors.tertiary
        },
        label = "squiggleColor",
    )

    // Phase of the wave in turns (1 = one full wavelength).
    val phase = remember { Animatable(0f) }
    LaunchedEffect(checking, ambient, reduced) {
        if (reduced || !(checking || ambient)) return@LaunchedEffect
        val millisPerWave = if (checking) 450 else 2_400
        while (true) {
            phase.animateTo(phase.value + 1f, tween(millisPerWave, easing = LinearEasing))
            phase.snapTo(phase.value % 1f)
        }
    }

    val path = remember { Path() }
    Canvas(modifier) {
        val strokePx = 4.dp.toPx()
        val wavelength = 28.dp.toPx()
        val mid = size.height / 2f
        val maxAmp = (size.height / 2f - strokePx).coerceAtLeast(0f)
        val amp = maxAmp * amplitude
        val shift = phase.value * wavelength
        path.reset()
        var x = 0f
        val step = 3f
        path.moveTo(0f, mid + amp * sin(((0f - shift) / wavelength) * 2f * PI.toFloat()))
        while (x <= size.width) {
            x += step
            val y = mid + amp * sin(((x - shift) / wavelength) * 2f * PI.toFloat())
            path.lineTo(x.coerceAtMost(size.width), y)
        }
        drawPath(path, color, style = Stroke(width = strokePx, cap = StrokeCap.Round))
    }
}

/** Opens a link in the browser (or whichever app handles it). */
private fun Context.openLink(url: String) {
    try {
        startActivity(Intent(Intent.ACTION_VIEW, url.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: ActivityNotFoundException) {
        // No browser installed: nothing sensible to open it with.
    }
}
