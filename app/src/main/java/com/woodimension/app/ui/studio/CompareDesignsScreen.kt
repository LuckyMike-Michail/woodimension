package com.woodimension.app.ui.studio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.woodimension.app.data.model.Design
import com.woodimension.app.data.model.MeasurementUnit
import com.woodimension.app.data.model.Measurements
import com.woodimension.app.data.model.PriceEstimator
import com.woodimension.app.data.model.WoodType
import com.woodimension.app.data.model.pieceSize
import com.woodimension.app.data.repository.DesignRepository
import com.woodimension.app.designsystem.LocalMeasurementUnit
import com.woodimension.app.designsystem.component.CircleBackButton
import com.woodimension.app.designsystem.component.EmptyState
import com.woodimension.app.designsystem.rememberWoodHaptics
import com.woodimension.app.ui.AppViewModelProvider
import com.woodimension.app.ui.barColors
import com.woodimension.app.ui.fadingContent
import com.woodimension.app.ui.fadingTopBar
import com.woodimension.app.ui.paddingExceptTop
import com.woodimension.app.ui.rememberScreenFade
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class CompareDesignsViewModel(designs: DesignRepository) : ViewModel() {
    /** Saved designs, newest first; null until loaded. */
    val designs: StateFlow<List<Design>?> = designs.designs
        .map { list -> list.sortedByDescending { it.updatedAt } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

/** What's compared: up to [MAX] saved designs, or one design shown in each wood. */
object DesignComparison {
    const val MAX = 3

    /** Starts with the two most recently changed designs. */
    fun initialSelection(designs: List<Design>): List<Long> = designs.take(2).map { it.id }

    /** Tapping a design adds it (dropping the oldest pick when full) or removes it. */
    fun toggle(selected: List<Long>, id: Long): List<Long> = when {
        id in selected -> selected - id
        selected.size >= MAX -> selected.drop(1) + id
        else -> selected + id
    }

    /** The columns: the picked designs, or one design in every wood. */
    fun columns(designs: List<Design>, selected: List<Long>): List<Pair<String, Design>> {
        val picked = selected.mapNotNull { id -> designs.firstOrNull { it.id == id } }
        return if (picked.size == 1) {
            val design = picked.single()
            WoodType.entries.map { wood ->
                (if (wood.isAvailable) wood.displayName else "${wood.displayName} (coming soon)") to design.copy(wood = wood)
            }
        } else {
            picked.map { design ->
                val twin = picked.count { it.name == design.name } > 1 && design.reference.isNotBlank()
                (if (twin) "${design.name} · ${design.reference.takeLast(4)}" else design.name) to design
            }
        }
    }

    /** The rows compared, label to one value per column. */
    fun rows(columns: List<Design>, unit: MeasurementUnit): List<Pair<String, List<String>>> = listOf(
        "Estimated price" to columns.map { PriceEstimator.estimate(it).label },
        "Approximate size" to columns.map { Measurements.size(it.pieceSize(), unit) },
        "Product" to columns.map { it.category.shortName },
        "Wood" to columns.map { it.wood.displayName },
        "Shape" to columns.map { it.shape.displayName },
        "Text" to columns.map { it.text.ifBlank { "None" } },
        "Font" to columns.map { it.font.displayName },
        "Text size" to columns.map { it.textSize.label },
        "Engraving depth" to columns.map { it.depth.displayName },
        "Pattern" to columns.map { it.pattern.displayName },
        "Text position" to columns.map { it.textPositionLabel() },
    )
}

/** Saved designs side by side (Studio › My designs › Compare). Pick one to see it in each wood. */
@Composable
fun CompareDesignsScreen(
    onBack: () -> Unit,
    viewModel: CompareDesignsViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val designs by viewModel.designs.collectAsStateWithLifecycle()
    val unit = LocalMeasurementUnit.current
    val haptics = rememberWoodHaptics()
    var selection by rememberSaveable { mutableStateOf<List<Long>?>(null) }
    val fade = rememberScreenFade()
    Scaffold(
        topBar = {
            Box(Modifier.fadingTopBar(fade)) {
                TopAppBar(
                    colors = fade.barColors(),
                    title = { Text("Compare designs", modifier = Modifier.padding(start = 8.dp)) },
                    navigationIcon = { CircleBackButton(onBack) },
                )
            }
        },
    ) { padding ->
        val list = designs ?: return@Scaffold
        if (list.isEmpty()) {
            EmptyState(
                icon = Icons.Rounded.Compare,
                title = "No saved designs yet",
                message = "Save a design in Creative Studio to compare it here.",
                modifier = Modifier.padding(padding).padding(top = 48.dp),
            )
            return@Scaffold
        }
        val selected = (selection ?: DesignComparison.initialSelection(list)).filter { id -> list.any { it.id == id } }
        val columns = DesignComparison.columns(list, selected)
        Box(Modifier.fillMaxSize().fadingContent(fade).paddingExceptTop(padding), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(top = padding.calculateTopPadding())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    "Pick up to ${DesignComparison.MAX} designs. Pick just one to see it in each wood.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    list.forEach { design ->
                        FilterChip(
                            selected = design.id in selected,
                            onClick = {
                                haptics.tick()
                                selection = DesignComparison.toggle(selected, design.id)
                            },
                            // Designs with the same name are told apart by the end of their reference.
                            label = {
                                val twin = list.count { it.name == design.name } > 1 && design.reference.isNotBlank()
                                Text(if (twin) "${design.name} · ${design.reference.takeLast(4)}" else design.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            },
                        )
                    }
                }
                if (columns.isEmpty()) {
                    Text("Pick a design above to start.", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(vertical = 24.dp))
                } else {
                val surface = MaterialTheme.colorScheme.surfaceContainer
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    columns.forEach { (title, design) ->
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Surface(shape = RoundedCornerShape(24.dp), color = surface) {
                                DesignPreview(design, Modifier.fillMaxWidth().aspectRatio(1f).padding(4.dp), holeColor = surface)
                            }
                            Text(
                                title,
                                style = MaterialTheme.typography.titleSmall,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 6.dp).semantics { heading() },
                            )
                        }
                    }
                }
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Column(Modifier.fillMaxWidth().padding(16.dp)) {
                        DesignComparison.rows(columns.map { it.second }, unit).forEachIndexed { index, (label, values) ->
                            if (index > 0) HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
                            // Values that differ between the designs are shown in bold.
                            val differs = values.distinct().size > 1
                            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 2.dp)) {
                                values.forEach { value ->
                                    Text(
                                        value,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (differs) FontWeight.Bold else FontWeight.Normal,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                }
                }
                Text(
                    "Differences are in bold. Prices and sizes are estimates; Woodimension confirms them before anything is made.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 24.dp),
                )
            }
        }
    }
}
