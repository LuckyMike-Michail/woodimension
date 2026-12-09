package com.woodimension.app.ui.collection

import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.woodimension.app.data.model.RegisteredProduct
import com.woodimension.app.data.model.ShelfAppearance
import com.woodimension.app.data.preferences.ShelfArrangement
import com.woodimension.app.designsystem.component.ProductImage
import com.woodimension.app.designsystem.component.woodGrain
import com.woodimension.app.designsystem.rememberWoodHaptics
import com.woodimension.app.designsystem.theme.LocalAmbientMotion
import com.woodimension.app.designsystem.theme.LocalReducedMotion
import com.woodimension.app.designsystem.theme.WoodBrand
import com.woodimension.app.designsystem.theme.WoodMotion
import com.woodimension.app.designsystem.theme.isPerformanceMode

/**
 * The virtual display shelf: wooden planks (birch or spruce) with the registered pieces
 * standing on them. Tap a piece to pick it up, then tap a spot to put it there (pieces swap
 * if the spot is taken). Every step is a tap with a spoken label, so it works with screen
 * readers and without drag gestures.
 */
@Composable
internal fun VirtualShelf(
    products: List<RegisteredProduct>,
    arrangement: Map<Long, Int>,
    appearance: ShelfAppearance,
    selectedId: Long?,
    onSelect: (Long?) -> Unit,
    onPlace: (slot: Int) -> Unit,
    onOpen: (Long) -> Unit,
    lighting: Boolean,
    modifier: Modifier = Modifier,
) {
    val slotCount = ShelfArrangement.slotCount(products.size)
    val bySlot = products.associateBy { arrangement[it.id] ?: -1 }
    val (plank, grain) = when (appearance) {
        ShelfAppearance.Birch -> WoodBrand.BirchWood to WoodBrand.BirchGrain
        ShelfAppearance.Spruce -> WoodBrand.SpruceWood to WoodBrand.SpruceGrain
    }
    val selected = products.firstOrNull { it.id == selectedId }
    val haptics = rememberWoodHaptics()
    val wall = MaterialTheme.colorScheme.surfaceContainerLow
    // The lamp shows whenever Shelf lighting is on (not in Performance mode); its sway and the dust only move while
    // the app is being used, and keep still with Reduce motion.
    val lightOn = lighting && !isPerformanceMode
    val lampMoves = lightOn && !LocalReducedMotion.current && LocalAmbientMotion.current
    // Shelf lighting (Experimental): a lamp hanging above the shelves, its warm light falling on them, with dust
    // drifting in the beam. The time is read only while drawing, so the shelf itself never recomposes for it.
    var lampTime by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    if (lampMoves) {
        LaunchedEffect(Unit) {
            // Carries on from where it paused.
            val from = lampTime
            val start = androidx.compose.runtime.withFrameNanos { it }
            while (true) androidx.compose.runtime.withFrameNanos { lampTime = from + (it - start) / 1_000_000_000f }
        }
    }
    val dust = remember { ShelfDust.make() }

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // What's happening, in words: picking up, moving, done.
        Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.secondaryContainer) {
            Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (selected == null) "Tap a piece to move it." else "Moving ${selected.productName}: tap a spot on the shelf.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.weight(1f).padding(vertical = 10.dp),
                )
                if (selected != null) {
                    TextButton(onClick = { onOpen(selected.id) }) { Text("Open") }
                    TextButton(onClick = { onSelect(null) }) { Text("Done") }
                }
            }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(wall)
                .drawWithContent {
                    drawContent()
                    if (lightOn) drawShelfLamp(lampTime, dust)
                }
                // Room at the top for the lamp.
                .padding(start = 12.dp, end = 12.dp, top = if (lightOn) 64.dp else 16.dp, bottom = 16.dp),
        ) {
            // Wide screens (tablets, unfolded foldables, landscape): two shelves side by side, each
            // still four places long, so pieces keep the same places as on a phone.
            androidx.compose.foundation.layout.BoxWithConstraints {
            val shelvesAcross = if (maxWidth >= 640.dp) 2 else 1
            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                (0 until slotCount / ShelfArrangement.SlotsPerRow).chunked(shelvesAcross).forEach { pair ->
                  Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                  pair.forEach { row ->
                    Column(Modifier.weight(1f)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            (0 until ShelfArrangement.SlotsPerRow).forEach { col ->
                                val slot = row * ShelfArrangement.SlotsPerRow + col
                                val product = bySlot[slot]
                                ShelfSlot(
                                    product = product,
                                    slot = slot,
                                    isSelected = product != null && product.id == selectedId,
                                    awaitingPlacement = selected != null,
                                    onClick = {
                                        haptics.tick()
                                        when {
                                            selected != null && product?.id == selected.id -> onSelect(null)
                                            selected != null -> onPlace(slot)
                                            product != null -> onSelect(product.id)
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        // The plank the pieces stand on.
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(16.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .woodGrain(plank, grain, seed = 17 + row),
                        )
                        Box(Modifier.fillMaxWidth().height(6.dp).padding(horizontal = 6.dp).background(Color.Black.copy(alpha = 0.12f), RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp)))
                    }
                  }
                  // An odd last shelf keeps its half width instead of stretching.
                  if (pair.size < shelvesAcross) Spacer(Modifier.weight(1f))
                  }
                }
            }
            }
        }
    }
}

@Composable
private fun ShelfSlot(
    product: RegisteredProduct?,
    slot: Int,
    isSelected: Boolean,
    awaitingPlacement: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduced = LocalReducedMotion.current
    val lift by animateFloatAsState(if (isSelected) 1.1f else 1f, WoodMotion.spatial(), label = "shelfLift")
    // A newly placed piece springs up into view.
    val appear = remember(product?.id) { Animatable(if (reduced || product == null) 1f else 0.6f) }
    LaunchedEffect(product?.id) { if (!reduced) appear.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 300f)) }
    val outline = MaterialTheme.colorScheme.primary
    val label = when {
        product == null && awaitingPlacement -> "Empty spot ${slot + 1}. Tap to place here."
        product == null -> "Empty spot ${slot + 1}"
        isSelected -> "${product.productName}, picked up. Tap again to put it back."
        awaitingPlacement -> "${product.productName}. Tap to swap places."
        else -> "${product.productName}. Tap to pick up and move."
    }
    Box(
        modifier
            .aspectRatio(0.78f)
            .clip(RoundedCornerShape(16.dp))
            .then(
                if (product == null && awaitingPlacement) Modifier.border(1.5.dp, outline.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                else Modifier,
            )
            .clickable(enabled = product != null || awaitingPlacement, role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = label
                selected = isSelected
            },
        contentAlignment = Alignment.BottomCenter,
    ) {
        if (product != null) {
            Column(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val s = lift * appear.value
                        scaleX = s
                        scaleY = s
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)
                    }
                    .then(if (isSelected) Modifier.border(2.dp, outline, RoundedCornerShape(16.dp)) else Modifier)
                    .padding(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
            ) {
                ProductImage(category = product.category, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().aspectRatio(1f))
                Spacer(Modifier.height(4.dp))
                Text(
                    product.productName.substringBefore(" · "),
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else {
            Spacer(Modifier.width(1.dp))
        }
    }
}
