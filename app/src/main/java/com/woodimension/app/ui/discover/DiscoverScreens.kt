package com.woodimension.app.ui.discover

import com.woodimension.app.ui.sideBarBleed
import com.woodimension.app.ui.sideBarContentPadding
import com.woodimension.app.ui.rememberScreenFade
import com.woodimension.app.ui.fadingContent
import com.woodimension.app.ui.fadingTopBar
import com.woodimension.app.ui.barColors
import com.woodimension.app.ui.paddingExceptTop
import com.woodimension.app.designsystem.component.CircleBackButton
import androidx.compose.ui.unit.Dp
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
import com.woodimension.app.data.model.LabsStatus
import com.woodimension.app.data.model.Poll
import com.woodimension.app.designsystem.component.ExpressiveButton
import com.woodimension.app.designsystem.component.WoodLoadingIndicator
import androidx.compose.foundation.background
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material3.RadioButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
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
        LazyColumn(contentPadding = sideBarContentPadding(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 32.dp)) {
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
                LazyRow(modifier = Modifier.sideBarBleed(), contentPadding = sideBarContentPadding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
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
                LazyRow(modifier = Modifier.sideBarBleed(), contentPadding = sideBarContentPadding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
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
        Spacer(Modifier.height(12.dp))
        DevelopmentProgress(project.status)
    }
}

/** Development stages in order; a project's status says how far along it is. */
private val DevelopmentStages = listOf(LabsStatus.Planned, LabsStatus.Exploring, LabsStatus.Prototype, LabsStatus.Testing)

/** "Planned → Exploring → Prototype → Testing", with the stages reached filled in. */
@Composable
private fun DevelopmentProgress(status: LabsStatus) {
    val reached = DevelopmentStages.indexOf(status)
    Column {
        Text("Development progress", style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Development stage ${reached + 1} of ${DevelopmentStages.size}: ${status.label}" }) {
            DevelopmentStages.forEachIndexed { i, stage ->
                Column(Modifier.weight(1f)) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .background(
                                if (i <= reached) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                                RoundedCornerShape(50),
                            ),
                    )
                    Text(stage.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/** A community poll: pick an option and vote once. Results show only if Woodimension publishes them. */
@Composable
private fun PollCard(poll: Poll, sending: Boolean, onVote: (String) -> Unit) {
    var choice by rememberSaveable(poll.id) { mutableStateOf<String?>(null) }
    val open = poll.isOpen(java.time.Instant.now())
    val voted = poll.myVote != null
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Tag(poll.topic.label)
                if (poll.isSample) Tag("Sample", containerColor = MaterialTheme.colorScheme.surfaceContainerHighest, contentColor = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(poll.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            Text(poll.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            poll.options.forEach { option ->
                val selected = (poll.myVote ?: choice) == option.id
                Row(
                    Modifier
                        .fillMaxWidth()
                        .selectable(selected = selected, enabled = open && !voted && !sending, role = Role.RadioButton) { choice = option.id }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = selected, onClick = null, enabled = open && !voted)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(option.label, style = MaterialTheme.typography.bodyLarge)
                        if (option.description.isNotBlank()) Text(option.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (poll.resultsPublished && option.votes != null) Text("${option.votes}", style = MaterialTheme.typography.labelLarge)
                }
            }
            Text(
                when {
                    voted -> "You voted. " + if (poll.resultsPublished) "Results are published." else "Results appear here if Woodimension publishes them."
                    !open -> "Closed."
                    else -> "Closes ${poll.closesAt.atZone(java.time.ZoneId.systemDefault()).toLocalDate()}. One vote each, and it can't be changed."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (open && !voted) {
                ExpressiveButton(
                    text = if (sending) "Sending vote…" else "Vote",
                    onClick = { choice?.let(onVote) },
                    enabled = choice != null && !sending,
                    icon = Icons.Rounded.HowToVote,
                )
            }
        }
    }
}

/** Incomplete ideas, shown only with Settings › Experimental features › Feature previews. */
private data class FeaturePreview(val title: String, val description: String)

private val FeaturePreviews = listOf(
    FeaturePreview("Display rooms", "Arrange your shelves in a whole room, with lighting and wall colours."),
    FeaturePreview("Design gallery", "Browse designs Woodimension has made for inspiration and start from one."),
    FeaturePreview("Gift notes", "Add a printed note to a piece when you request it as a gift."),
)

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

    val fade = rememberScreenFade()

    Scaffold(
        topBar = {
            Box(Modifier.fadingTopBar(fade)) {
                TopAppBar(
                    colors = fade.barColors(),
                    title = { Text(wood?.name ?: "Wood Library", modifier = Modifier.padding(start = 8.dp)) },
                    navigationIcon = { CircleBackButton(onBack) },
                )
            }
        },
    ) { padding ->
        if (wood == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { Text("Wood not found.") }
        } else {
            Box(Modifier.fillMaxSize().fadingContent(fade).paddingExceptTop(padding), contentAlignment = Alignment.TopCenter) {
                Column(
                    Modifier
                        .widthIn(max = 640.dp)
                        .verticalScroll(rememberScrollState())
                        // Starts below the bar, but scrolls up under it.
                        .padding(top = padding.calculateTopPadding())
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

    val fade = rememberScreenFade()

    Scaffold(
        topBar = {
            Box(Modifier.fadingTopBar(fade)) {
                TopAppBar(
                    colors = fade.barColors(),
                    title = { Text(guide?.title ?: "Wood care", modifier = Modifier.padding(start = 8.dp)) },
                    navigationIcon = { CircleBackButton(onBack) },
                )
            }
        },
    ) { padding ->
        if (guide == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { Text("Guide not found.") }
        } else {
            val completed = state.completedCount(guide)
            val done = completed == guide.steps.size
            Box(Modifier.fillMaxSize().fadingContent(fade).paddingExceptTop(padding), contentAlignment = Alignment.TopCenter) {
                Column(
                    Modifier
                        .widthIn(max = 640.dp)
                        .verticalScroll(rememberScrollState())
                        // Starts below the bar, but scrolls up under it.
                        .padding(top = padding.calculateTopPadding())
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
private fun LabsHeading(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier.padding(top = 16.dp, start = 4.dp).semantics { heading() },
    )
}

@Composable
fun LabsScreen(
    onBack: () -> Unit,
    viewModel: LabsViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptics = rememberWoodHaptics()
    val fade = rememberScreenFade()
    Scaffold(
        topBar = {
            Box(Modifier.fadingTopBar(fade)) {
                TopAppBar(
                    colors = fade.barColors(),
                    title = { Text("Woodimension Labs", modifier = Modifier.padding(start = 8.dp)) },
                    navigationIcon = { CircleBackButton(onBack) },
                )
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().fadingContent(fade),
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp,
                top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                DemoNotice("Labs is Woodimension's research corner: material experiments, prototypes, ideas and community polls. None of these can be ordered yet.")
            }

            // Projects, grouped by how far along they are.
            listOf(
                "Material experiments and testing" to LabsStatus.Testing,
                "Prototype showcase" to LabsStatus.Prototype,
                "Exploring" to LabsStatus.Exploring,
                "Planned" to LabsStatus.Planned,
            ).forEach { (heading, status) ->
                val projects = state.labs.filter { it.status == status }
                if (projects.isNotEmpty()) {
                    item(key = "h-$status") { LabsHeading(heading) }
                    items(projects, key = { it.id }) { project -> LabsCard(project) }
                }
            }

            item(key = "pollsHeader") { LabsHeading("Community polls") }
            when (val polls = state.polls) {
                PollsState.Loading -> item(key = "pollsLoading") {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { WoodLoadingIndicator(Modifier.size(56.dp)) }
                }
                is PollsState.Unavailable -> item(key = "pollsOff") { DemoNotice(polls.message) }
                is PollsState.Error -> item(key = "pollsError") {
                    Column {
                        DemoNotice(polls.message)
                        TextButton(onClick = viewModel::loadPolls) { Text("Try again") }
                    }
                }
                is PollsState.Ready -> {
                    if (state.votingSample) {
                        item(key = "pollsSample") {
                            DemoNotice("Demo build: these are sample polls. Your vote stays on this phone, and no results are shown because there are no real votes.")
                        }
                    }
                    if (polls.polls.isEmpty()) item(key = "noPolls") { Text("No polls are open right now.", style = MaterialTheme.typography.bodyMedium) }
                    items(polls.polls, key = { "poll-" + it.id }) { poll ->
                        PollCard(poll, sending = state.sendingVote == poll.id) { option ->
                            haptics.click()
                            viewModel.vote(poll.id, option)
                        }
                    }
                    state.voteMessage?.let { message -> item(key = "voteMessage") { Text(message, color = MaterialTheme.colorScheme.error) } }
                }
            }

            if (state.featurePreviews) {
                item(key = "previewsHeader") { LabsHeading("Feature previews") }
                item(key = "previewsNote") { DemoNotice("Experimental: early looks at ideas. They don't work yet and may never ship.") }
                items(FeaturePreviews, key = { "preview-" + it.title }) { preview ->
                    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(20.dp)) {
                            Tag("Preview · not working yet", containerColor = MaterialTheme.colorScheme.tertiaryContainer)
                            Spacer(Modifier.height(8.dp))
                            Text(preview.title, style = MaterialTheme.typography.titleMedium)
                            Text(preview.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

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
