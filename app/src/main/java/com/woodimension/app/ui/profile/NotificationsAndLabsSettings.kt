package com.woodimension.app.ui.profile

import androidx.compose.foundation.layout.fillMaxSize
import com.woodimension.app.ui.rememberScreenFade
import com.woodimension.app.ui.fadingContent
import com.woodimension.app.ui.fadingTopBar
import com.woodimension.app.ui.barColors
import com.woodimension.app.ui.paddingExceptTop
import com.woodimension.app.designsystem.component.CircleBackButton
import androidx.compose.foundation.layout.Box
import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PrecisionManufacturing
import androidx.compose.material.icons.rounded.Preview
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.woodimension.app.WoodimensionApplication
import com.woodimension.app.data.model.NotificationCategory
import com.woodimension.app.designsystem.component.DemoNotice
import com.woodimension.app.ui.AppViewModelProvider

private val NotificationCategory.icon: ImageVector
    get() = when (this) {
        NotificationCategory.DesignApproval -> Icons.Rounded.Verified
        NotificationCategory.ChangesRequested -> Icons.Rounded.EditNote
        NotificationCategory.Manufacturing -> Icons.Rounded.PrecisionManufacturing
        NotificationCategory.ReadyForCollection -> Icons.Rounded.Inventory2
        NotificationCategory.Registration -> Icons.Rounded.CheckCircle
        NotificationCategory.Achievements -> Icons.Rounded.Celebration
        NotificationCategory.Polls -> Icons.Rounded.HowToVote
        NotificationCategory.Updates -> Icons.Rounded.SystemUpdate
        NotificationCategory.CareReminders -> Icons.Rounded.Spa
        NotificationCategory.News -> Icons.Rounded.Campaign
        NotificationCategory.Support -> Icons.Rounded.SupportAgent
    }

private val NotificationCategory.tone: IconTone
    get() = when (this) {
        NotificationCategory.DesignApproval, NotificationCategory.ReadyForCollection -> IconTone.Green
        NotificationCategory.ChangesRequested -> IconTone.Peach
        NotificationCategory.Manufacturing -> IconTone.Blue
        NotificationCategory.Registration -> IconTone.Teal
        NotificationCategory.Achievements -> IconTone.Purple
        NotificationCategory.Polls -> IconTone.Lavender
        NotificationCategory.Updates -> IconTone.Cyan
        NotificationCategory.CareReminders -> IconTone.Green
        NotificationCategory.News -> IconTone.Blue
        NotificationCategory.Support -> IconTone.Cyan
    }

/**
 * Settings › Notifications: each category on or off. Android's permission prompt appears only
 * when a notification is switched on and permission is missing, and only once; after that the
 * screen points to Android's settings instead of asking again.
 */
@Composable
fun NotificationSettingsScreen(
    onBack: () -> Unit,
    viewModel: ProfileViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val prefs = state.preferences.notifications
    val context = LocalContext.current
    val notifier = remember(context) { (context.applicationContext as WoodimensionApplication).container.notifier }
    val pushAvailable = remember(context) { (context.applicationContext as WoodimensionApplication).container.pushAvailable }
    var granted by remember { mutableStateOf(notifier.permissionGranted()) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> granted = ok || notifier.permissionGranted() }

    fun toggle(category: NotificationCategory, on: Boolean) {
        viewModel.setNotificationCategory(category, on)
        if (on && !granted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !prefs.permissionAsked) {
            viewModel.markNotificationPermissionAsked()
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val fade = rememberScreenFade()

    Scaffold(
        topBar = {
            Box(Modifier.fadingTopBar(fade)) {
                TopAppBar(
                    colors = fade.barColors(),
                    title = { Text("Notifications", modifier = Modifier.padding(start = 8.dp)) },
                    navigationIcon = { CircleBackButton(onBack) },
                )
            }
        },
    ) { padding ->
        LazyColumn(modifier = Modifier.fillMaxSize().fadingContent(fade), contentPadding = PaddingValues(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 32.dp)) {
            item {
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Choose what Woodimension may tell you about. Nothing promotional is ever sent, and order details are hidden on the lock screen.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    if (!granted && (prefs.permissionAsked || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU)) {
                        DemoNotice("Notifications are off for Woodimension in Android's settings, so none can appear. You can turn them on there.")
                        TextButton(onClick = {
                            context.startActivity(
                                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                            )
                        }) { Text("Open Android notification settings") }
                    }
                }
            }
            item { SettingsSectionHeader("On this phone") }
            item {
                SettingsGroup {
                    NotificationCategory.entries.filter { !it.needsServer }.forEach { category ->
                        tile {
                            SettingSwitch(
                                icon = category.icon, tone = category.tone, title = category.label,
                                subtitle = category.description + " Shown only when the app isn't open.",
                                checked = prefs.isOn(category), onCheckedChange = { toggle(category, it) },
                            )
                        }
                    }
                }
            }
            item { SettingsSectionHeader("From Woodimension") }
            item {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                    if (pushAvailable) {
                        Text(
                            "These come from Woodimension over the internet. Only the ones you switch on are used, and order updates never name your product or price.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    } else {
                        DemoNotice(
                            "Not active in this version: these need Woodimension's notification service. You can choose now; nothing is sent until it is available.",
                        )
                    }
                }
            }
            item {
                SettingsGroup {
                    NotificationCategory.entries.filter { it.needsServer }.forEach { category ->
                        tile {
                            SettingSwitch(
                                icon = category.icon, tone = category.tone, title = category.label,
                                subtitle = category.description + if (category.private) " Details hidden on the lock screen." else "",
                                checked = prefs.isOn(category), onCheckedChange = { toggle(category, it) },
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Settings › Experimental features: off by default, each one clearly unfinished, and a reset
 * that only turns these off (registered products, designs and orders are untouched).
 */
@Composable
fun ExperimentalFeaturesScreen(
    onBack: () -> Unit,
    viewModel: ProfileViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val experimental = state.preferences.experimental
    val fade = rememberScreenFade()
    Scaffold(
        topBar = {
            Box(Modifier.fadingTopBar(fade)) {
                TopAppBar(
                    colors = fade.barColors(),
                    title = { Text("Experimental features", modifier = Modifier.padding(start = 8.dp)) },
                    navigationIcon = { CircleBackButton(onBack) },
                )
            }
        },
    ) { padding ->
        LazyColumn(modifier = Modifier.fillMaxSize().fadingContent(fade), contentPadding = PaddingValues(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 32.dp)) {
            item {
                Column(Modifier.padding(horizontal = 16.dp)) {
                    DemoNotice("These features are unfinished and may change, look odd or be removed. They're off unless you turn them on.")
                }
            }
            item { SettingsSectionHeader("Experiments") }
            item {
                SettingsGroup {
                    tile {
                        SettingSwitch(
                            icon = Icons.Rounded.Science, tone = IconTone.Lavender, title = "Allow experimental features",
                            subtitle = "Turns on the switches below",
                            checked = experimental.enabled, onCheckedChange = viewModel::setExperimental,
                        )
                    }
                    tile {
                        SettingSwitch(
                            icon = Icons.Rounded.LightMode, tone = IconTone.Peach, title = "Shelf lighting (unstable)",
                            subtitle = "A lamp hangs over your virtual display shelf and shines down on it, with dust floating in the light. It keeps still with Reduce motion, and isn't shown in Performance mode.",
                            checked = experimental.shelfLighting, onCheckedChange = viewModel::setExperimentalShelfLighting,
                            enabled = experimental.enabled,
                        )
                    }
                    tile {
                        SettingSwitch(
                            icon = Icons.Rounded.Preview, tone = IconTone.Blue, title = "Feature previews (incomplete)",
                            subtitle = "Early looks at ideas in Woodimension Labs. They don't do anything yet.",
                            checked = experimental.featurePreviews, onCheckedChange = viewModel::setExperimentalFeaturePreviews,
                            enabled = experimental.enabled,
                        )
                    }
                    tile {
                        SettingSwitch(
                            icon = Icons.Rounded.BlurOn, tone = IconTone.Teal, title = "Fading interfaces (unstable)",
                            subtitle = "Content softly blurs and fades into the title bar on Home, Discover, Profile and the other tabs as you scroll. Blur needs Android 12 or newer.",
                            checked = experimental.fadingBars, onCheckedChange = viewModel::setExperimentalFadingBars,
                            enabled = experimental.enabled,
                        )
                    }
                    tile {
                        SettingSwitch(
                            icon = Icons.Rounded.Science, tone = IconTone.Peach, title = "Theme shockwave (experimental)",
                            subtitle = "Switching between light and dark: the content slowly zooms out and blurs, then the new theme ripples across the screen like a drop landing in a pond: soft rings with fading streaks of light, and the old look melting away behind them. To light it rises from the bottom; to dark it falls from the top. Not used with Reduce motion.",
                            checked = experimental.themeShockwave, onCheckedChange = viewModel::setExperimentalThemeShockwave,
                            enabled = experimental.enabled,
                        )
                    }
                }
            }
            item {
                TextButton(onClick = viewModel::resetExperimental, modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                    Text("Reset experimental settings")
                }
            }
            item {
                Text(
                    "Resetting only turns these experiments off. Your products, designs, orders and other settings stay as they are.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
            }
        }
    }
}
