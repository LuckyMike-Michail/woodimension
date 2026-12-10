package com.woodimension.app.ui.home

import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.material.icons.rounded.Schedule
import android.text.format.DateUtils
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.EaseInOutCubic
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.Redeem
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.woodimension.app.data.model.CatalogProduct
import com.woodimension.app.data.model.DeskDecorCategories
import com.woodimension.app.data.model.Design
import com.woodimension.app.data.model.HomeWidget
import com.woodimension.app.data.model.ProductCategory
import com.woodimension.app.data.model.SeasonIcon
import com.woodimension.app.data.model.SeasonalBanner
import com.woodimension.app.designsystem.theme.LocalReducedMotion
import com.woodimension.app.designsystem.rememberWoodHaptics
import com.woodimension.app.ui.common.CatalogProductCard
import com.woodimension.app.ui.studio.DesignPreview

private val SeasonIcon.vector: ImageVector
    get() = when (this) {
        SeasonIcon.Gift -> Icons.Rounded.Redeem
        SeasonIcon.Sparkle -> Icons.Rounded.AutoAwesome
        SeasonIcon.Heart -> Icons.Rounded.Favorite
        SeasonIcon.Flower -> Icons.Rounded.LocalFlorist
        SeasonIcon.Book -> Icons.Rounded.CollectionsBookmark
        SeasonIcon.Sun -> Icons.Rounded.WbSunny
        SeasonIcon.School -> Icons.Rounded.School
        SeasonIcon.Cup -> Icons.Rounded.LocalCafe
    }

/**
 * The seasonal banner: what the time of year is about, with one button. At Christmas it's a snowy scene that follows
 * the time of day ([hourSetting], or the clock when that's null), with a clock button to choose.
 */
@Composable
internal fun SeasonalBannerCard(banner: SeasonalBanner, onAction: () -> Unit, hourSetting: Float? = null, onSetHour: (Float?) -> Unit = {}) {
    val colors = MaterialTheme.colorScheme
    val haptics = rememberWoodHaptics()
    val festive = banner.festive
    // Live: the phone's clock, checked every half minute.
    val clock by androidx.compose.runtime.produceState(currentHour()) {
        while (true) { kotlinx.coroutines.delay(30_000); value = currentHour() }
    }
    val hour = hourSetting ?: clock
    val sky = remember(hour) { skyAt(hour) }
    var choosingTime by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
    Surface(
        color = if (festive) sky.top else colors.primaryContainer,
        contentColor = if (festive) sky.text else colors.onPrimaryContainer,
        shape = RoundedCornerShape(32.dp),
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp).fillMaxWidth(),
    ) {
        Box {
            if (festive) FestiveScene(hour, Modifier.matchParentSize())
            Row(
                Modifier.padding(start = 24.dp, end = 20.dp, top = if (festive) 36.dp else 24.dp, bottom = if (festive) 28.dp else 24.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(banner.eyebrow.uppercase(), style = MaterialTheme.typography.labelLarge, color = if (festive) sky.eyebrow else colors.primary)
                    Text(banner.title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
                    Text(banner.body, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(6.dp))
                    Button(
                        onClick = { haptics.click(); onAction() },
                        colors = if (festive) {
                            ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F), contentColor = Color.White)
                        } else {
                            ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary)
                        },
                    ) { Text(banner.button) }
                }
                Spacer(Modifier.width(12.dp))
                if (festive) {
                    // Room for the cottage and the snowman.
                    Spacer(Modifier.width(112.dp))
                } else {
                    Surface(shape = CircleShape, color = colors.tertiaryContainer, contentColor = colors.onTertiaryContainer, modifier = Modifier.size(88.dp)) {
                        Box(contentAlignment = Alignment.Center) { Icon(banner.icon.vector, contentDescription = null, modifier = Modifier.size(40.dp)) }
                    }
                }
            }
            if (festive) {
                // The banner's time of day: Live, or one you choose.
                Surface(
                    onClick = { haptics.click(); choosingTime = true },
                    shape = RoundedCornerShape(50),
                    color = (if (sky.darkText) Color.White else Color.Black).copy(alpha = 0.32f),
                    contentColor = sky.text,
                    modifier = Modifier.align(Alignment.TopEnd).padding(top = 28.dp, end = 14.dp)
                        .semantics { contentDescription = "Banner time: " + (hourSetting?.let { clockText(it) } ?: "live") },
                ) {
                    Row(Modifier.padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(hourSetting?.let { clockText(it) } ?: "Live", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
    if (choosingTime) BannerTimeDialog(hourSetting, clock, onSetHour) { choosingTime = false }
}

private fun currentHour(): Float = java.time.LocalTime.now().let { it.hour + it.minute / 60f }

/** "07:00" for 7.0, "16:45" for 16.75. */
internal fun clockText(hour: Float): String {
    val minutes = ((hour * 60).toInt()).coerceIn(0, 24 * 60 - 1)
    return "%02d:%02d".format(minutes / 60, minutes % 60)
}

/** Live (the banner follows the clock), or a time you choose: by sliding, or with a quick pick. Changes show straight away. */
@Composable
private fun BannerTimeDialog(hourSetting: Float?, clock: Float, onSetHour: (Float?) -> Unit, onDismiss: () -> Unit) {
    val haptics = rememberWoodHaptics()
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Schedule, contentDescription = null) },
        title = { Text("Banner time") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "The Christmas banner follows the time of day: sunrise at about 7, a bright sky by day, sunset at about 4 to 5 and night from 6.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = hourSetting == null, onClick = { haptics.tick(); onSetHour(null) }, label = { Text("Live") })
                    FilterChip(selected = hourSetting != null, onClick = { haptics.tick(); onSetHour(hourSetting ?: clock) }, label = { Text("Choose a time") })
                }
                if (hourSetting == null) {
                    Text("Following your phone's clock (now ${clockText(clock)}).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Text(clockText(hourSetting), style = MaterialTheme.typography.headlineSmall)
                    androidx.compose.material3.Slider(
                        value = hourSetting,
                        onValueChange = { onSetHour((it * 4).toInt() / 4f) }, // quarter hours
                        valueRange = 0f..23.75f,
                        modifier = Modifier.semantics { contentDescription = "Banner time" },
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("Sunrise" to 7f, "Day" to 11f, "Sunset" to 16.75f, "Night" to 21f).forEach { (label, h) ->
                            FilterChip(selected = hourSetting == h, onClick = { haptics.tick(); onSetHour(h) }, label = { Text(label) })
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } },
    )
}

/** Your latest designs, drawn as they'll be made, and a tile to start a new one. */
@Composable
internal fun YourDesignsRow(designs: List<Design>, onOpen: (Design) -> Unit, onNew: () -> Unit, modifier: Modifier = Modifier) {
    val haptics = rememberWoodHaptics()
    LazyRow(
        modifier = modifier,
        contentPadding = com.woodimension.app.ui.sideBarContentPadding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // No keys: with them the row would stay on "New design" when the saved designs arrive a moment later.
        items(designs) { design ->
            Column(
                Modifier.width(128.dp).semantics(mergeDescendants = true) {},
            ) {
                Surface(
                    onClick = { haptics.click(); onOpen(design) },
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                ) {
                    DesignPreview(design, Modifier.padding(4.dp), holeColor = MaterialTheme.colorScheme.surfaceContainerHigh)
                }
                Spacer(Modifier.height(6.dp))
                Text(design.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "Edited " + editedWhen(design.updatedAt.toEpochMilli()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }
        item {
            val outline = MaterialTheme.colorScheme.primary
            Column(Modifier.width(128.dp)) {
                val tileShape = MaterialTheme.shapes.large
                Surface(
                    onClick = { haptics.click(); onNew() },
                    shape = tileShape,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .semantics { contentDescription = "New design" },
                ) {
                    Box(
                        Modifier.fillMaxWidth().aspectRatio(1f).dashedOutline(outline, tileShape),
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Rounded.Add, contentDescription = null, tint = outline, modifier = Modifier.size(36.dp)) }
                }
                Spacer(Modifier.height(6.dp))
                Text("New design", style = MaterialTheme.typography.titleSmall)
                Text("Keychains, name stands, ornaments and more", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
            }
        }
    }
}

/**
 * A dashed outline that follows [shape], drawn half a line inside the edge so the tile's own rounded clip never cuts
 * into it at the corners.
 */
private fun Modifier.dashedOutline(color: Color, shape: androidx.compose.ui.graphics.Shape): Modifier = drawBehind {
    val stroke = 2.dp.toPx()
    val inset = stroke / 2
    val outline = shape.createOutline(androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke), layoutDirection, this)
    translate(inset, inset) {
        drawOutline(
            outline, color,
            style = Stroke(width = stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx()))),
        )
    }
}

/** Shortcuts into the Shop by kind of product. */
@Composable
internal fun CategoryChips(onOpen: (Set<ProductCategory>) -> Unit) {
    val haptics = rememberWoodHaptics()
    val choices = listOf(
        "All" to emptySet(),
        "Keychains" to setOf(ProductCategory.Keychain),
        "Coasters" to setOf(ProductCategory.Coaster),
        "Bookmarks" to setOf(ProductCategory.Bookmark),
        "Desk decor" to DeskDecorCategories,
    )
    FlowRow(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        choices.forEachIndexed { i, (label, categories) ->
            FilterChip(selected = i == 0, onClick = { haptics.click(); onOpen(categories) }, label = { Text(label) })
        }
    }
}

/** Featured products, two to a row. */
@Composable
internal fun FeaturedGrid(products: List<CatalogProduct>, onOpen: (CatalogProduct) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        products.take(4).chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { product -> CatalogProductCard(product, onClick = { onOpen(product) }, modifier = Modifier.weight(1f)) }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/** Three steps from idea to piece. */
@Composable
internal fun HowItWorksCard() {
    val colors = MaterialTheme.colorScheme
    val steps = listOf(
        "Design" to "Add text or art in Creative Studio",
        "We engrave" to "Cut and engraved in real birch",
        "Ready to collect" to "We tell you when it's ready; pay when you collect",
    )
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = colors.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("How it works", style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                steps.forEachIndexed { i, (title, body) ->
                    Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Surface(shape = CircleShape, color = colors.tertiary, contentColor = colors.onTertiary, modifier = Modifier.size(40.dp)) {
                            Box(contentAlignment = Alignment.Center) { Text("${i + 1}", style = MaterialTheme.typography.titleMedium) }
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(title, style = MaterialTheme.typography.titleSmall)
                        Text(body, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

/**
 * One Home widget. While customising it zooms out a little and gains a border, with buttons to move it up or down or
 * remove it; taps on the widget itself rest until you're done (like Woodimension Studio's overview).
 */
@Composable
internal fun EditableHomeWidget(
    editing: Boolean,
    widget: HomeWidget,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
    content: @Composable () -> Unit,
) {
    val reduced = LocalReducedMotion.current
    val duration = if (reduced) 0 else 600
    val progress by animateFloatAsState(if (editing) 1f else 0f, tween(duration, easing = EaseInOutCubic), label = "editHomeWidget")
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(32.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = (8 * progress).dp, vertical = (4 * progress).dp)
            .graphicsLayer { val s = 1f - 0.03f * progress; scaleX = s; scaleY = s }
            .clip(shape)
            .border(BorderStroke(2.dp, colors.primary.copy(alpha = progress)), shape)
            .background(colors.primaryContainer.copy(alpha = 0.16f * progress))
            .padding(vertical = (8 * progress).dp),
    ) {
        AnimatedVisibility(
            visible = editing,
            enter = expandVertically(tween(duration, easing = EaseInOutCubic), expandFrom = Alignment.Top),
            exit = shrinkVertically(tween(duration, easing = EaseInOutCubic), shrinkTowards = Alignment.Top),
        ) {
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp).graphicsLayer { alpha = progress }, verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.DragIndicator, contentDescription = null, tint = colors.primary)
                Spacer(Modifier.width(8.dp))
                Text(widget.label, style = MaterialTheme.typography.titleSmall, color = colors.primary, modifier = Modifier.weight(1f))
                IconButton(onClick = onMoveUp, enabled = editing && canMoveUp) { Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Move ${widget.label} up") }
                IconButton(onClick = onMoveDown, enabled = editing && canMoveDown) { Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Move ${widget.label} down") }
                IconButton(onClick = onRemove, enabled = editing) { Icon(Icons.Rounded.Close, contentDescription = "Remove ${widget.label}") }
            }
        }
        Box {
            Column { content() }
            if (editing) Box(Modifier.matchParentSize().pointerInput(Unit) { detectTapGestures { } })
        }
    }
}

/** The widgets that aren't on Home, to add back, and the way back to the standard Home. */
@Composable
internal fun AddHomeWidgetDialog(hidden: List<HomeWidget>, onAdd: (HomeWidget) -> Unit, onReset: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
        title = { Text("Add a widget") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (hidden.isEmpty()) Text("Every widget is already on Home. Remove one with ✕ to add it again later.", style = MaterialTheme.typography.bodyMedium)
                hidden.forEach { widget ->
                    Surface(
                        onClick = { onAdd(widget) },
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Add ${widget.label}: ${widget.description}" },
                    ) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(widget.label, style = MaterialTheme.typography.titleMedium)
                                Text(widget.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Icon(Icons.Rounded.AddCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                TextButton(onClick = onReset) { Text("Reset to the standard Home") }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}

/** "2 days ago", "yesterday", or a date ("Nov 28, 2026") for older designs. */
private fun editedWhen(millis: Long): String {
    val text = DateUtils.getRelativeTimeSpanString(millis, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString()
    return if (text.firstOrNull()?.isDigit() == true || text.startsWith("Yesterday") || text.startsWith("Today") || text.startsWith("In ")) text.replaceFirstChar { it.lowercase() } else text
}
