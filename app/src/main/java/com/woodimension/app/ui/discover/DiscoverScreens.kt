package com.woodimension.app.ui.discover

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.EmojiObjects
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material.icons.automirrored.rounded.Announcement
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.woodimension.app.data.model.CareGuide
import com.woodimension.app.data.model.LabsProject
import com.woodimension.app.data.model.WoodAvailability
import com.woodimension.app.data.model.WoodLibraryEntry
import com.woodimension.app.designsystem.component.DemoNotice
import com.woodimension.app.designsystem.component.ExpandableCard
import com.woodimension.app.designsystem.component.MorphingIconBlob
import com.woodimension.app.designsystem.component.SectionHeader
import com.woodimension.app.designsystem.component.Tag
import com.woodimension.app.designsystem.component.WoodSwatch
import com.woodimension.app.designsystem.rememberWoodHaptics
import com.woodimension.app.designsystem.theme.WoodMotion
import com.woodimension.app.ui.AppViewModelProvider
import com.woodimension.app.ui.tabScreenInsets
import com.woodimension.app.ui.TabTitle
import com.woodimension.app.ui.navigation.TopLevelDestination
import com.woodimension.app.designsystem.theme.LocalButtonBorder
import com.woodimension.app.ui.common.CatalogProductCard

private fun WoodAvailability.label(): String = when (this) {
    WoodAvailability.Available -> "Available"
    WoodAvailability.ComingSoon -> "Coming soon"
    WoodAvailability.LibraryOnly -> "Library only"
}

// ---------------------------------------------------------------------------------------
// Discover hub
// ---------------------------------------------------------------------------------------

@Composable
fun DiscoverScreen(
    onOpenWood: (String) -> Unit,
    onOpenGuide: (String) -> Unit,
    onOpenProduct: (String) -> Unit,
    onOpenCatalogue: () -> Unit,
    onOpenLabs: () -> Unit,
    viewModel: DiscoverViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    TabTitle(destination = TopLevelDestination.Discover, title = "Discover")

    Scaffold(contentWindowInsets = tabScreenInsets()) { padding ->
        LazyColumn(contentPadding = PaddingValues(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 32.dp)) {
            item(key = "woodHeader") { SectionHeader("Wood Library") }
            item(key = "woodIntro") {
                Text(
                    "Explored ${state.exploredWoods.size} of ${state.woods.size} woods",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 10.dp),
                )
            }
            item(key = "woods") {
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(state.woods, key = { it.id }) { wood ->
                        WoodCard(wood, explored = wood.id in state.exploredWoods, onClick = { onOpenWood(wood.id) })
                    }
                }
            }

            item(key = "labsHeader") { SectionHeader("Woodimension Labs", actionLabel = "See all", onAction = onOpenLabs) }
            items(state.labs.take(2), key = { "lab-" + it.id }) { project ->
                LabsCard(project, Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
            }

            item(key = "catalogueHeader") { SectionHeader("Product Catalogue", actionLabel = "Browse all", onAction = onOpenCatalogue) }
            item(key = "catalogue") {
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(state.products, key = { it.id }) { product ->
                        CatalogProductCard(product, onClick = { onOpenProduct(product.id) }, modifier = Modifier.width(184.dp))
                    }
                }
            }

            item(key = "careHeader") { SectionHeader("Wood Care") }
            items(state.guides, key = { "guide-" + it.id }) { guide ->
                CareGuideRow(
                    guide = guide,
                    completed = state.completedCount(guide),
                    onClick = { onOpenGuide(guide.id) },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun WoodCard(wood: WoodLibraryEntry, explored: Boolean, onClick: () -> Unit) {
    val haptics = rememberWoodHaptics()
    Surface(
        onClick = {
            haptics.click()
            onClick()
        },
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = LocalButtonBorder.current,
        modifier = Modifier.width(156.dp),
    ) {
        Column(Modifier.padding(10.dp)) {
            Box {
                WoodSwatch(
                    Color(wood.baseColor), Color(wood.grainColor), seed = wood.id.hashCode(),
                    modifier = Modifier.fillMaxWidth().height(96.dp),
                    shape = RoundedCornerShape(20.dp),
                )
                if (explored) {
                    Icon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = "Explored",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.align(Alignment.TopEnd).padding(6.dp),
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(wood.name, style = MaterialTheme.typography.titleMedium)
            Text(wood.availability.label(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun LabsCard(project: LabsProject, modifier: Modifier = Modifier) {
    ExpandableCard(
        title = project.title,
        subtitle = project.summary,
        modifier = modifier,
        leading = {
            MorphingIconBlob(
                Icons.Rounded.EmojiObjects, size = 44.dp,
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        },
    ) {
        Tag(project.status.label)
        Spacer(Modifier.height(8.dp))
        Text(project.details, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun CareGuideRow(guide: CareGuide, completed: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val done = completed == guide.steps.size
    Surface(
        onClick = onClick, modifier = modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow, border = LocalButtonBorder.current,
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            MorphingIconBlob(if (done) Icons.Rounded.CheckCircle else Icons.Rounded.Spa, size = 48.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(guide.title, style = MaterialTheme.typography.titleMedium)
                Text(guide.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(progress = { completed.toFloat() / guide.steps.size }, modifier = Modifier.fillMaxWidth())
            }
            Spacer(Modifier.width(12.dp))
            Text("$completed/${guide.steps.size}", style = MaterialTheme.typography.labelLarge)
        }
    }
}

// ---------------------------------------------------------------------------------------
// Wood detail
// ---------------------------------------------------------------------------------------

@Composable
fun WoodDetailScreen(
    woodId: String,
    onBack: () -> Unit,
    viewModel: DiscoverViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val wood = viewModel.wood(woodId)
    LaunchedEffect(woodId) { if (wood != null) viewModel.onWoodViewed(woodId) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(wood?.name ?: "Wood Library") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") } },
            )
        },
    ) { padding ->
        if (wood == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { Text("Wood not found.") }
        } else {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
                Column(
                    Modifier
                        .widthIn(max = 640.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    WoodSwatch(
                        Color(wood.baseColor), Color(wood.grainColor), seed = wood.id.hashCode(),
                        modifier = Modifier.fillMaxWidth().height(200.dp),
                        shape = RoundedCornerShape(40.dp),
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(wood.name, style = MaterialTheme.typography.displaySmall)
                            Text(wood.botanicalName, style = MaterialTheme.typography.titleMedium.copy(fontStyle = FontStyle.Italic), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Tag(wood.availability.label())
                    }
                    WoodFactCard(Icons.Rounded.Palette, "Appearance", wood.appearance)
                    WoodFactCard(Icons.Rounded.Grain, "Texture", wood.texture)
                    WoodFactCard(Icons.Rounded.Security, "Durability", wood.durability)
                    WoodFactCard(Icons.Rounded.Spa, "Care", wood.care)
                    WoodFactCard(Icons.Rounded.EmojiObjects, "Did you know?", wood.funFact)
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun WoodFactCard(icon: ImageVector, title: String, body: String) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(18.dp)) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(14.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(4.dp))
                Text(body, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

// ---------------------------------------------------------------------------------------
// Care guide
// ---------------------------------------------------------------------------------------

@Composable
fun CareGuideScreen(
    guideId: String,
    onBack: () -> Unit,
    viewModel: DiscoverViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val guide = viewModel.guide(guideId)
    val haptics = rememberWoodHaptics()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(guide?.title ?: "Wood care") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") } },
            )
        },
    ) { padding ->
        if (guide == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { Text("Guide not found.") }
        } else {
            val completed = state.completedCount(guide)
            val done = completed == guide.steps.size
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
                Column(
                    Modifier
                        .widthIn(max = 640.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(guide.summary, style = MaterialTheme.typography.bodyLarge)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("About ${guide.minutes} minutes", style = MaterialTheme.typography.labelLarge)
                    }
                    LinearProgressIndicator(progress = { completed.toFloat() / guide.steps.size }, modifier = Modifier.fillMaxWidth())
                    guide.steps.forEachIndexed { index, step ->
                        val checked = state.isStepDone(guide, index)
                        val container by animateColorAsState(
                            if (checked) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                            WoodMotion.effects(),
                            label = "stepColor",
                        )
                        Surface(
                            onClick = {
                                haptics.toggle(!checked)
                                viewModel.toggleStep(guide.id, index)
                            },
                            shape = RoundedCornerShape(if (checked) 28.dp else 18.dp),
                            color = container,
                            border = LocalButtonBorder.current,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = checked, onCheckedChange = null)
                                Spacer(Modifier.width(8.dp))
                                Text("${index + 1}. $step", style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                    }
                    AnimatedVisibility(visible = done) {
                        Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.primaryContainer) {
                            Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                                MorphingIconBlob(
                                    Icons.Rounded.Spa, size = 52.dp,
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                )
                                Spacer(Modifier.width(14.dp))
                                Text("Guide complete. Your wood is in good hands.", style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------
// Labs
// ---------------------------------------------------------------------------------------

@Composable
fun LabsScreen(
    onBack: () -> Unit,
    viewModel: LabsViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptics = rememberWoodHaptics()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Woodimension Labs") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") } },
            )
        },
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp,
                top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                DemoNotice("Labs shows experiments and ideas. None of these are available to order yet.")
            }
            items(state.labs, key = { it.id }) { project -> LabsCard(project) }

            // Workshop news archive: everything posted on Home, including what you dismissed.
            item(key = "newsHeader") {
                Text(
                    "Workshop news",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier
                        .padding(top = 16.dp, start = 4.dp)
                        .semantics { heading() },
                )
                Text(
                    "Everything posted on Home. Dismissed news stays here, and you can put it back on Home.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp),
                )
            }
            items(state.announcements, key = { "news-" + it.id }) { announcement ->
                val dismissed = announcement.id in state.dismissed
                ExpandableCard(
                    title = announcement.title,
                    subtitle = announcement.summary,
                    leading = {
                        MorphingIconBlob(
                            Icons.AutoMirrored.Rounded.Announcement, size = 44.dp,
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                    },
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Tag(announcement.tag)
                        if (dismissed) {
                            Tag(
                                "Dismissed from Home",
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(announcement.body, style = MaterialTheme.typography.bodyMedium)
                    if (dismissed) {
                        Spacer(Modifier.height(4.dp))
                        TextButton(onClick = {
                            haptics.click()
                            viewModel.showOnHome(announcement.id)
                        }) {
                            Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Show on Home again")
                        }
                    }
                }
            }
        }
    }
}
