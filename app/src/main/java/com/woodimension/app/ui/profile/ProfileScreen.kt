package com.woodimension.app.ui.profile

import androidx.compose.material.icons.rounded.Explore
import com.woodimension.app.ui.barColors
import com.woodimension.app.ui.fadingContent
import com.woodimension.app.ui.fadingTopBar
import com.woodimension.app.ui.rememberScreenFade
import androidx.compose.material.icons.rounded.Lightbulb
import com.woodimension.app.ui.sideBarContentPadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.ViewModule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.foundation.selection.toggleable
import com.woodimension.app.data.content.isDemoBuild
import com.woodimension.app.data.model.AchievementState
import com.woodimension.app.data.model.Design
import com.woodimension.app.data.preferences.UserPreferencesRepository
import com.woodimension.app.designsystem.component.AchievementBadge
import com.woodimension.app.designsystem.component.CloverIcon
import com.woodimension.app.designsystem.component.MorphingIconBlob
import com.woodimension.app.designsystem.shapes.OrganicShape
import com.woodimension.app.designsystem.shapes.OrganicShapes
import com.woodimension.app.designsystem.shapes.rememberFreshShape
import com.woodimension.app.designsystem.component.SectionHeader
import com.woodimension.app.designsystem.component.StatTile
import com.woodimension.app.designsystem.component.Tag
import com.woodimension.app.designsystem.rememberWoodHaptics
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import com.woodimension.app.ui.AppViewModelProvider
import com.woodimension.app.ui.common.DeleteDesignDialog
import com.woodimension.app.ui.common.DesignMenu
import com.woodimension.app.ui.common.RenameDesignDialog
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Science
import androidx.compose.ui.platform.LocalContext
import com.woodimension.app.designsystem.theme.LocalButtonBorder
import com.woodimension.app.ui.tabScreenInsets
import com.woodimension.app.ui.TabTitle
import com.woodimension.app.ui.navigation.TopLevelDestination
import com.woodimension.app.ui.studio.DesignPreview

@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    onEditDesign: (Long) -> Unit,
    onOpenAbout: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenPerformance: () -> Unit,
    onOpenUpdates: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onOpenWhatsNew: () -> Unit,
    onReplayIntroduction: () -> Unit,
    onTakeTour: () -> Unit = {},
    onOpenOrders: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    onOpenWatch: () -> Unit = {},
    onOpenSupport: () -> Unit = {},
    onRequestFeature: () -> Unit = {},
    onOpenYourData: () -> Unit = {},
    onOpenExperimental: () -> Unit = {},
    onOpenAchievement: (String) -> Unit = {},
    viewModel: ProfileViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val prefs = state.preferences
    val haptics = rememberWoodHaptics()
    var editingName by rememberSaveable { mutableStateOf(false) }
    var confirmReset by rememberSaveable { mutableStateOf(false) }
    var selectedAchievement by remember { mutableStateOf<AchievementState?>(null) }
    var designToDelete by remember { mutableStateOf<Design?>(null) }
    var designToRename by remember { mutableStateOf<Design?>(null) }

    // Opened from the avatar on Home (the Shop has its place in the navigation bar).
    val fade = rememberScreenFade()
    Scaffold(
        topBar = {
            Box(Modifier.fadingTopBar(fade)) {
                androidx.compose.material3.TopAppBar(
                    colors = fade.barColors(),
                    title = { Text("Profile", modifier = Modifier.padding(start = 8.dp)) },
                    navigationIcon = { com.woodimension.app.designsystem.component.CircleBackButton(onBack) },
                )
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fadingContent(fade),
            contentPadding = sideBarContentPadding(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 32.dp),
        ) {
            item(key = "header") {
                ProfileHeader(
                    name = prefs.displayName,
                    unlocked = state.achievements.count { it.isUnlocked },
                    total = state.achievements.size,
                    onEditName = { editingName = true },
                )
            }

            item(key = "statsHeader") { SectionHeader("Collection") }
            item(key = "stats") {
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatTile(state.stats.products.toString(), "Products", Icons.Rounded.CollectionsBookmark, Modifier.weight(1f))
                        StatTile(
                            state.stats.categories.toString(), "Categories", Icons.Rounded.Category, Modifier.weight(1f),
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatTile(
                            state.stats.favourites.toString(), "Favourites", Icons.Rounded.Favorite, Modifier.weight(1f),
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        StatTile(
                            state.stats.shelved.toString(), "On shelves", Icons.Rounded.ViewModule, Modifier.weight(1f),
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            item(key = "ordersHeader") { SettingsSectionHeader("Orders") }
            item(key = "orders") {
                SettingsGroup {
                    tile {
                        NavigationRow(
                            title = "My orders",
                            subtitle = "Drafts, manufacturing requests and order tracking",
                            onClick = {
                                haptics.click()
                                onOpenOrders()
                            },
                            leading = { SettingIcon(Icons.AutoMirrored.Rounded.ReceiptLong, IconTone.Peach) },
                        )
                    }
                }
            }

            item(key = "achievementsHeader") { SectionHeader("Achievement gallery") }
            item(key = "achievements") {
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    state.achievements.chunked(3).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            row.forEach { achievement ->
                                AchievementTile(achievement, Modifier.weight(1f)) {
                                    haptics.click()
                                    onOpenAchievement(achievement.definition.id.key)
                                }
                            }
                            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }

            item(key = "designsHeader") { SectionHeader("Saved designs") }
            if (state.designs.isEmpty()) {
                item(key = "noDesigns") {
                    Text(
                        "Designs you save in Creative Studio appear here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                }
            }
            items(state.designs, key = { "design-${it.id}" }) { design ->
                SavedDesignRow(
                    design,
                    onEdit = { onEditDesign(design.id) },
                    onDelete = { designToDelete = design },
                    onRename = { designToRename = design },
                    onDuplicate = { viewModel.duplicateDesign(design.id) },
                )
            }

            item(key = "settingsHeader") { SettingsSectionHeader("Settings") }
            item(key = "settings") {
                SettingsGroup {
                    tile {
                        NavigationRow(
                            title = "Appearance",
                            subtitle = "Theme, colours, buttons, motion, text size and cm or inches",
                            onClick = {
                                haptics.click()
                                onOpenAppearance()
                            },
                            // The palette on a clover keeps its own shape.
                            leading = {
                                CloverIcon(
                                    Icons.Rounded.Palette, size = 48.dp,
                                    containerColor = IconTone.Purple.container, contentColor = IconTone.Purple.content,
                                )
                            },
                        )
                    }
                    tile {
                        NavigationRow(
                            title = "Performance",
                            subtitle = prefs.performanceMode.description(),
                            onClick = {
                                haptics.click()
                                onOpenPerformance()
                            },
                            leading = { SettingIcon(Icons.Rounded.Speed, IconTone.Green) },
                        )
                    }
                    tile {
                        NavigationRow(
                            title = "Notifications",
                            subtitle = "Choose which updates you'd like",
                            onClick = {
                                haptics.click()
                                onOpenNotifications()
                            },
                            leading = { SettingIcon(Icons.Rounded.Notifications, IconTone.Cyan) },
                        )
                    }
                    tile {
                        NavigationRow(
                            title = "Wear OS watch",
                            subtitle = "Orders, collection and news on your wrist",
                            onClick = {
                                haptics.click()
                                onOpenWatch()
                            },
                            leading = { SettingIcon(Icons.Rounded.Watch, IconTone.Green) },
                        )
                    }
                    tile {
                        NavigationRow(
                            title = "Help & support",
                            subtitle = "Write to Woodimension (optional)",
                            onClick = {
                                haptics.click()
                                onOpenSupport()
                            },
                            leading = { SettingIcon(Icons.Rounded.SupportAgent, IconTone.Teal) },
                        )
                    }
                    tile {
                        NavigationRow(
                            title = "Request a feature",
                            subtitle = "Tell Woodimension your idea (optional)",
                            onClick = {
                                haptics.click()
                                onRequestFeature()
                            },
                            leading = { SettingIcon(Icons.Rounded.Lightbulb, IconTone.Peach) },
                        )
                    }
                    tile {
                        NavigationRow(
                            title = "Experimental features",
                            subtitle = if (prefs.experimental.enabled) "On · unfinished features" else "Off",
                            onClick = {
                                haptics.click()
                                onOpenExperimental()
                            },
                            leading = { SettingIcon(Icons.Rounded.Science, IconTone.Lavender) },
                        )
                    }
                    tile {
                        NavigationRow(
                            title = "Your data",
                            subtitle = "Export, restore or delete everything on this phone",
                            onClick = onOpenYourData,
                            leading = { SettingIcon(Icons.Rounded.SaveAlt, IconTone.Green) },
                        )
                    }
                    tile {
                        NavigationRow(
                            title = "Send diagnostics",
                            subtitle = "Optional problem report you review first",
                            onClick = onOpenDiagnostics,
                            leading = { SettingIcon(Icons.Rounded.BugReport, IconTone.Red) },
                        )
                    }
                    tile {
                        NavigationRow(
                            title = "Take the app tour",
                            subtitle = "A quick look at the most important parts of Home",
                            onClick = {
                                haptics.click()
                                onTakeTour()
                            },
                            leading = { SettingIcon(Icons.Rounded.Explore, IconTone.Green) },
                        )
                    }
                    tile {
                        NavigationRow(
                            title = "Replay introduction",
                            subtitle = "See the welcome tour again",
                            onClick = {
                                haptics.click()
                                onReplayIntroduction()
                            },
                            leading = { SettingIcon(Icons.Rounded.AutoAwesome, IconTone.Lavender) },
                        )
                    }
                }
            }

            item(key = "updatesHeader") { SettingsSectionHeader("Updates") }
            item(key = "updates") {
                // Read from the installed app, so it always matches versionName in build.gradle.kts.
                val context = LocalContext.current
                val version = remember(context) {
                    runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty()
                }
                SettingsGroup {
                    tile {
                        NavigationRow(
                            title = "Check for updates",
                            subtitle = if (version.isBlank()) "See if a newer version is out" else "You have version $version",
                            onClick = {
                                haptics.click()
                                onOpenUpdates()
                            },
                            leading = { SettingIcon(Icons.Rounded.SystemUpdate, IconTone.Cyan) },
                        )
                    }
                    tile {
                        NavigationRow(
                            title = "What's new",
                            subtitle = "Everything that's changed in each version",
                            onClick = {
                                haptics.click()
                                onOpenWhatsNew()
                            },
                            leading = { SettingIcon(Icons.Rounded.NewReleases, IconTone.Green) },
                        )
                    }
                }
            }

            item(key = "aboutHeader") { SettingsSectionHeader("About") }
            item(key = "about") {
                SettingsGroup {
                    tile {
                        NavigationRow(
                            title = "About Woodimension",
                            subtitle = "Our story, this app and the typeface",
                            onClick = onOpenAbout,
                            leading = { SettingIcon(Icons.Rounded.Info, IconTone.Blue) },
                        )
                    }
                    tile {
                        NavigationRow(
                            title = "Privacy information",
                            subtitle = "What's stored, where, and what's shared",
                            onClick = onOpenPrivacy,
                            leading = { SettingIcon(Icons.Rounded.Lock, IconTone.Teal) },
                        )
                    }
                    tile {
                        // In release builds this clears the user's real data, so it isn't called "demo".
                        NavigationRow(
                            title = if (isDemoBuild) "Reset demo data" else "Reset app data",
                            subtitle = "Clear products, designs and badges",
                            onClick = { confirmReset = true },
                            leading = { SettingIcon(Icons.Rounded.Refresh, IconTone.Peach) },
                        )
                    }
                }
            }
            item(key = "version") {
                // Read from the installed app, so it always matches versionName in build.gradle.kts.
                val context = LocalContext.current
                val version = remember(context) {
                    runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty()
                }
                Text(
                    if (isDemoBuild) "Woodimension prototype $version · demonstration features are labelled" else "Woodimension $version",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                )
            }
        }
    }

    if (editingName) {
        NameDialog(
            initial = prefs.displayName,
            onDismiss = { editingName = false },
            onSave = {
                viewModel.setDisplayName(it)
                editingName = false
            },
        )
    }

    selectedAchievement?.let { achievement ->
        AlertDialog(
            onDismissRequest = { selectedAchievement = null },
            icon = { AchievementBadge(achievement.definition, unlocked = achievement.isUnlocked, progress = achievement.fraction, size = 64.dp) },
            title = { Text(achievement.definition.title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(achievement.definition.description)
                    if (achievement.isUnlocked) {
                        Text("Unlocked", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                    } else {
                        Text("How: ${achievement.definition.hint}", style = MaterialTheme.typography.bodySmall)
                        Text("Progress: ${achievement.progress}/${achievement.definition.target}", style = MaterialTheme.typography.labelLarge)
                    }
                }
            },
            confirmButton = { TextButton(onClick = { selectedAchievement = null }) { Text("Close") } },
        )
    }

    designToRename?.let { design ->
        RenameDesignDialog(
            initial = design.name,
            onDismiss = { designToRename = null },
            onRename = { name ->
                viewModel.renameDesign(design.id, name)
                designToRename = null
            },
        )
    }

    designToDelete?.let { design ->
        DeleteDesignDialog(
            name = design.name,
            onConfirm = {
                viewModel.deleteDesign(design.id)
                designToDelete = null
            },
            onDismiss = { designToDelete = null },
        )
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text(if (isDemoBuild) "Reset demo data?" else "Reset app data?") },
            text = { Text("This permanently removes your registered products, saved designs, achievements and learning progress from this device. Appearance and accessibility settings are kept.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.resetDemoData()
                    confirmReset = false
                }) { Text("Reset") }
            },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun ProfileHeader(name: String, unlocked: Int, total: Int, onEditName: () -> Unit) {
    // Free-standing card, matching the Home header: 32dp corners all round, with a margin.
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        shape = RoundedCornerShape(32.dp),
        modifier = Modifier
            .padding(start = 16.dp, end = 16.dp, top = 8.dp)
            .fillMaxWidth(),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // A different shape every time Profile opens.
            Surface(
                shape = OrganicShape(rememberFreshShape("profile-avatar", OrganicShapes.Avatar)),
                color = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary,
                modifier = Modifier.size(96.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        name.trim().firstOrNull()?.uppercase() ?: "W",
                        style = MaterialTheme.typography.displaySmall,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(name.ifBlank { "Woodimension maker" }, style = MaterialTheme.typography.headlineMedium)
                IconButton(onClick = onEditName) { Icon(Icons.Rounded.Edit, contentDescription = "Edit display name") }
            }
            Text("$unlocked of $total badges · no account needed", style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun AchievementTile(achievement: AchievementState, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick, modifier = modifier, shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow, border = LocalButtonBorder.current,
    ) {
        Column(Modifier.padding(vertical = 14.dp, horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            AchievementBadge(achievement.definition, unlocked = achievement.isUnlocked, progress = achievement.fraction, size = 64.dp)
            Spacer(Modifier.height(8.dp))
            Text(
                achievement.definition.title,
                style = MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!achievement.isUnlocked && achievement.definition.target > 1) {
                Text(
                    "${achievement.progress}/${achievement.definition.target}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SavedDesignRow(
    design: Design,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
) {
    Surface(
        onClick = onEdit,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = LocalButtonBorder.current,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 5.dp),
    ) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                DesignPreview(design, Modifier.size(68.dp), holeColor = MaterialTheme.colorScheme.surfaceContainer)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(design.name, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    "${design.category.shortName} · ${design.shape.displayName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (design.isComplete) {
                    Spacer(Modifier.height(4.dp))
                    Tag("Complete")
                }
            }
            IconButton(onClick = onEdit) { Icon(Icons.Rounded.Palette, contentDescription = "Edit ${design.name} in Creative Studio") }
            DesignMenu(name = design.name, onRename = onRename, onDuplicate = onDuplicate, onDelete = onDelete)
        }
    }
}

@Composable
private fun NameDialog(initial: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Display name") },
        text = {
            Column {
                Text(
                    "Optional. Stored only on this device and used to greet you.",
                    style = MaterialTheme.typography.bodySmall,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(UserPreferencesRepository.MAX_NAME_LENGTH) },
                    singleLine = true,
                    label = { Text("Name") },
                )
            }
        },
        confirmButton = { TextButton(onClick = { onSave(name) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
