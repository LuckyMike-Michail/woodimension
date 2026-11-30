package com.woodimension.app.ui.orders

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.woodimension.app.data.model.Order
import com.woodimension.app.data.model.OrderIssue
import com.woodimension.app.data.model.OrderStage
import com.woodimension.app.data.model.ProductionEvent
import com.woodimension.app.designsystem.component.Tag
import com.woodimension.app.designsystem.rememberWoodHaptics
import com.woodimension.app.designsystem.theme.LocalButtonBorder
import com.woodimension.app.designsystem.theme.LocalReducedMotion
import com.woodimension.app.ui.studio.DesignPreview
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

internal val dateFormat: DateTimeFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
internal val dateTimeFormat: DateTimeFormatter = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)

internal fun Instant.localDate(): String = atZone(ZoneId.systemDefault()).toLocalDate().format(dateFormat)
internal fun Instant.localDateTime(): String = atZone(ZoneId.systemDefault()).format(dateTimeFormat)

/** A short label for where an order is: the issue if there is one, otherwise the stage. */
internal val Order.statusLabel: String get() = issue?.label ?: stage.label

/** Colour pair for an order's status, by meaning (not decoration). */
@Composable
internal fun Order.statusColors(): Pair<Color, Color> {
    val c = MaterialTheme.colorScheme
    return when {
        issue == OrderIssue.Declined || issue == OrderIssue.Cancelled -> c.errorContainer to c.onErrorContainer
        issue != null -> c.tertiaryContainer to c.onTertiaryContainer
        stage == OrderStage.ReadyForCollection -> c.primary to c.onPrimary
        stage == OrderStage.Collected -> c.secondaryContainer to c.onSecondaryContainer
        stage.isConfirmedOrder -> c.primaryContainer to c.onPrimaryContainer
        else -> c.surfaceContainerHighest to c.onSurfaceVariant
    }
}

internal val Order.statusIcon: ImageVector
    get() = when {
        issue == OrderIssue.Declined -> Icons.Rounded.Block
        issue == OrderIssue.Cancelled -> Icons.Rounded.Cancel
        issue == OrderIssue.ChangesRequested -> Icons.Rounded.EditNote
        issue == OrderIssue.Delayed -> Icons.Rounded.Schedule
        stage == OrderStage.ReadyForCollection -> Icons.Rounded.Inventory2
        stage == OrderStage.Collected -> Icons.Rounded.CheckCircle
        else -> Icons.Rounded.HourglassTop
    }

@Composable
internal fun OrderStatusTag(order: Order, modifier: Modifier = Modifier) {
    val (container, content) = order.statusColors()
    Tag(order.statusLabel, modifier = modifier, containerColor = container, contentColor = content, icon = order.statusIcon)
}

/** Order in a list: preview, name, reference, wood, status, dates and price. */
@Composable
internal fun OrderCard(order: Order, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val haptics = rememberWoodHaptics()
    Card(
        onClick = {
            haptics.click()
            onClick()
        },
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = LocalButtonBorder.current,
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                DesignPreview(order.design, Modifier.size(84.dp), holeColor = MaterialTheme.colorScheme.surfaceContainer)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(order.productName, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    order.reference,
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "${order.design.wood.displayName} · sent ${order.submittedAt.localDate()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                order.estimatedCollection?.let {
                    Text("Collect from ${it.format(dateFormat)}", style = MaterialTheme.typography.bodySmall)
                }
                order.confirmedPriceLabel?.let {
                    Text("Confirmed price $it", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp)) {
                    OrderStatusTag(order)
                    if (order.isSample) SampleTag()
                }
                if (order.sentVia.isOffline) {
                    Text("${order.sentVia.label} · won't update by itself", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
internal fun SampleTag(modifier: Modifier = Modifier) {
    Tag(
        "Sample",
        modifier = modifier.semantics { contentDescription = "Sample order from the demo build, not a real order" },
        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/**
 * The segmented production bar: one segment per stage, filled up to the current stage.
 * [animateFrom] is where filling starts (see SeenBefore): segments Woodimension has confirmed
 * since you last looked fill one after another. With Reduce motion they're just shown filled.
 */
@Composable
internal fun SegmentedOrderProgress(order: Order, animateFrom: Float, modifier: Modifier = Modifier) {
    val reduced = LocalReducedMotion.current
    val stages = Order.trackedStages
    val target = order.stage.ordinal + 1f
    val filled = remember(order.reference) { Animatable(if (reduced) target else animateFrom.coerceAtMost(target)) }
    LaunchedEffect(order.stage, reduced) {
        if (reduced) {
            filled.snapTo(target)
        } else {
            // About a third of a second per new segment, never longer than 1.6 s in all.
            val millis = (350 * (target - filled.value)).toInt().coerceIn(450, 1_600)
            filled.animateTo(target, tween(millis, easing = FastOutSlowInEasing))
        }
    }
    val colors = MaterialTheme.colorScheme
    val fill = when {
        order.issue?.ends == true -> colors.error
        order.issue != null -> colors.tertiary
        else -> colors.primary
    }
    val track = colors.surfaceContainerHighest
    val description = "Stage ${order.stage.ordinal + 1} of ${stages.size}: ${order.statusLabel}"
    Canvas(
        modifier
            .fillMaxWidth()
            .height(14.dp)
            .semantics { contentDescription = description },
    ) {
        val gap = 4.dp.toPx()
        val count = stages.size
        val segment = (size.width - gap * (count - 1)) / count
        val radius = CornerRadius(size.height / 2)
        for (i in 0 until count) {
            val left = i * (segment + gap)
            drawRoundRect(track, Offset(left, 0f), Size(segment, size.height), radius)
            val amount = (filled.value - i).coerceIn(0f, 1f)
            if (amount > 0f) drawRoundRect(fill, Offset(left, 0f), Size(segment * amount, size.height), radius)
        }
    }
}

/**
 * The timeline: every stage in order. Done stages show when they happened (from Woodimension's
 * updates); the current one is highlighted; later ones are greyed. Issues (changes requested,
 * delays, declines) appear where they happened, with Woodimension's message.
 */
@Composable
internal fun OrderTimeline(order: Order, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val stageEvents: Map<OrderStage, ProductionEvent> = order.events.filter { it.stage != null }.associateBy { it.stage!! }
    val issueEvents = order.events.filter { it.issue != null }
    val ended = order.issue?.ends == true
    Column(modifier) {
        Order.trackedStages.forEach { stage ->
            val done = stage.ordinal < order.stage.ordinal || (stage == order.stage && stage == OrderStage.Collected)
            val current = stage == order.stage && !done
            val upcoming = stage.ordinal > order.stage.ordinal
            val event = stageEvents[stage]
            TimelineRow(
                title = stage.label,
                detail = when {
                    upcoming && ended -> "Won't happen: ${order.issue?.label?.lowercase()}"
                    upcoming -> "Upcoming"
                    else -> listOfNotNull(event?.at?.localDateTime(), event?.message?.ifBlank { null }).joinToString(" · ").ifBlank { stage.description }
                },
                dotColor = when {
                    done -> colors.primary
                    current -> if (order.issue != null) colors.tertiary else colors.primary
                    else -> colors.outlineVariant
                },
                emphasised = current,
                muted = upcoming,
                isLast = stage == OrderStage.Collected && issueEvents.isEmpty(),
            )
            issueEvents.filter { issueAfter(it, stage, stageEvents) }.forEach { e ->
                TimelineRow(
                    title = e.issue!!.label,
                    detail = listOfNotNull(e.at.localDateTime(), e.message.ifBlank { null }).joinToString(" · "),
                    dotColor = if (e.issue.ends) colors.error else colors.tertiary,
                    emphasised = true,
                    muted = false,
                    isLast = false,
                )
            }
        }
    }
}

/** Places an issue event under the last stage reached before it happened. */
private fun issueAfter(event: ProductionEvent, stage: OrderStage, stageEvents: Map<OrderStage, ProductionEvent>): Boolean {
    val reached = stageEvents.filterValues { !it.at.isAfter(event.at) }.keys.maxByOrNull { it.ordinal } ?: OrderStage.Submitted
    return reached == stage
}

@Composable
private fun TimelineRow(title: String, detail: String, dotColor: Color, emphasised: Boolean, muted: Boolean, isLast: Boolean) {
    val lineColor = MaterialTheme.colorScheme.outlineVariant
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        Box(Modifier.width(28.dp).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
            Canvas(Modifier.fillMaxHeight().width(28.dp)) {
                val cx = size.width / 2
                val dotY = 12.dp.toPx()
                if (!isLast) drawLine(lineColor, Offset(cx, dotY), Offset(cx, size.height), strokeWidth = 2.dp.toPx())
                drawCircle(dotColor, radius = if (emphasised) 8.dp.toPx() else 6.dp.toPx(), center = Offset(cx, dotY))
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f).heightIn(min = 52.dp).padding(bottom = 12.dp)) {
            Text(
                title,
                style = if (emphasised) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyLarge,
                color = if (muted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            )
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
