package com.woodimension.app.ui.studio

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.woodimension.app.WoodimensionApplication
import com.woodimension.app.data.model.Design
import com.woodimension.app.data.model.DesignIdea
import com.woodimension.app.data.model.DesignIdeas
import com.woodimension.app.data.model.Occasion
import com.woodimension.app.data.model.ProductCategory
import com.woodimension.app.designsystem.component.CircleBackButton
import com.woodimension.app.designsystem.rememberWoodHaptics
import com.woodimension.app.ui.barColors
import com.woodimension.app.ui.fadingContent
import com.woodimension.app.ui.fadingTopBar
import com.woodimension.app.ui.rememberScreenFade
import kotlinx.coroutines.launch

/**
 * Ready-made designs to start from ([DesignIdeas]): pick one, say who it's for, and it opens in Creative Studio as a
 * new design, ready to request or change. [category] shows only that product's ideas.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IdeasScreen(onBack: () -> Unit, onOpenDesign: (Long) -> Unit, category: ProductCategory? = null) {
    val fade = rememberScreenFade()
    val haptics = rememberWoodHaptics()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var occasion by remember { mutableStateOf<Occasion?>(null) }
    var picked by remember { mutableStateOf<DesignIdea?>(null) }
    val ideas = remember(category) { if (category != null) DesignIdeas.forCategory(category) else DesignIdeas.ordered() }
    val occasions = remember(ideas) { Occasion.entries.filter { o -> ideas.any { o in it.occasions } } }
    val shown = ideas.filter { occasion == null || occasion in it.occasions }

    // Makes the idea for [name] as a new saved design and opens it in Creative Studio.
    fun make(idea: DesignIdea, name: String) {
        scope.launch {
            val designs = (context.applicationContext as WoodimensionApplication).container.designs
            val saved = designs.save(idea.personalise(name.ifBlank { idea.sampleName }))
            haptics.confirm()
            picked = null
            onOpenDesign(saved.id)
        }
    }

    Scaffold(
        topBar = {
            Box(Modifier.fadingTopBar(fade)) {
                TopAppBar(
                    colors = fade.barColors(),
                    title = { Text(if (category != null) "Ideas: ${category.shortName}" else "Ideas", modifier = Modifier.padding(start = 8.dp)) },
                    navigationIcon = { CircleBackButton(onBack) },
                )
            }
        },
    ) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Adaptive(170.dp),
            modifier = Modifier.fillMaxSize().fadingContent(fade),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Start from a ready-made design: pick one, say who it's for, and change anything you like in Creative Studio.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (occasions.size > 1) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item { FilterChip(selected = occasion == null, onClick = { haptics.tick(); occasion = null }, label = { Text("All") }) }
                            items(occasions) { o ->
                                FilterChip(selected = occasion == o, onClick = { haptics.tick(); occasion = if (occasion == o) null else o }, label = { Text(o.label) })
                            }
                        }
                    }
                }
            }
            items(shown, key = { it.id }) { idea -> IdeaCard(idea) { haptics.tick(); if (idea.nameLabel == null) make(idea, "") else picked = idea } }
        }
    }

    picked?.let { idea -> WhoIsItForDialog(idea, onDismiss = { picked = null }, onMake = { name -> make(idea, name) }) }
}

@Composable
private fun IdeaCard(idea: DesignIdea, onClick: () -> Unit) {
    val sample = remember(idea) { idea.personalise(idea.sampleName) }
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClickLabel = "Use this idea", onClick = onClick),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                DesignPreview(sample, Modifier.fillMaxWidth().aspectRatio(1f), holeColor = MaterialTheme.colorScheme.surfaceContainer)
            }
            Text(idea.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.semantics { heading() })
            Text(idea.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis)
            Text(sample.category.shortName + if (idea.photoHint) " · add your photo" else "", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        }
    }
}

/** "Who's it for?": the name goes into the idea's text, shown live on the piece. */
@Composable
private fun WhoIsItForDialog(idea: DesignIdea, onDismiss: () -> Unit, onMake: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    val preview: Design = idea.personalise(name.ifBlank { idea.sampleName })
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(idea.title) },
        text = {
            // Small enough, and scrollable, that Make it stays on screen above the keyboard.
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                    DesignPreview(preview, Modifier.fillMaxWidth().height(170.dp), holeColor = MaterialTheme.colorScheme.surfaceContainer)
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(Design.MAX_TEXT_LENGTH) },
                    label = { Text(idea.nameLabel ?: "Name") },
                    placeholder = { Text(idea.sampleName) },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (idea.photoHint) {
                    AssistChip(onClick = {}, label = { Text("Add your photo in Creative Studio next") })
                }
                Text("It opens in Creative Studio as a new design. Change anything you like.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = { Button(onClick = { onMake(name) }, enabled = name.isNotBlank()) { Text("Make it") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
