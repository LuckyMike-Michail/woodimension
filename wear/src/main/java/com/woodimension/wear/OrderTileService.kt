package com.woodimension.wear

import androidx.wear.protolayout.ActionBuilders
import androidx.wear.protolayout.ColorBuilders.argb
import androidx.wear.protolayout.DimensionBuilders.dp
import androidx.wear.protolayout.DimensionBuilders.expand
import androidx.wear.protolayout.DimensionBuilders.sp
import androidx.wear.protolayout.LayoutElementBuilders
import androidx.wear.protolayout.ModifiersBuilders
import androidx.wear.protolayout.ResourceBuilders
import androidx.wear.protolayout.TimelineBuilders
import androidx.wear.tiles.RequestBuilders
import androidx.wear.tiles.TileBuilders
import androidx.wear.tiles.TileService
import com.google.common.util.concurrent.ListenableFuture
import java.util.concurrent.Executor
import java.util.concurrent.TimeUnit

/** What the tile says. Pure, so it's tested on the computer. */
data class TileText(val heading: String, val title: String, val detail: String) {
    companion object {
        fun from(state: WatchState): TileText {
            if (!state.paired) return TileText("Woodimension", "Not paired", "Open the app to pair with your phone")
            val snapshot = state.snapshot ?: return TileText("Woodimension", "Waiting for your phone", "Open Woodimension on your phone")
            val order = snapshot.headline ?: return TileText("Woodimension", "Nothing in progress", "${snapshot.pieces.size} ${if (snapshot.pieces.size == 1) "piece" else "pieces"} in your collection")
            return TileText(order.group.label, order.name, "${order.status} · step ${order.step} of ${order.steps}")
        }
    }
}

/** The watch tile: your latest order at a glance. Tapping it opens the app. */
class OrderTileService : TileService() {
    override fun onTileRequest(requestParams: RequestBuilders.TileRequest): ListenableFuture<TileBuilders.Tile> {
        val text = TileText.from(WatchStore.get(this).state.value)
        val open = ModifiersBuilders.Clickable.Builder()
            .setId("open")
            .setOnClick(
                ActionBuilders.LaunchAction.Builder().setAndroidActivity(
                    ActionBuilders.AndroidActivity.Builder().setPackageName(packageName).setClassName(MainActivity::class.java.name).build(),
                ).build(),
            ).build()
        val column = LayoutElementBuilders.Column.Builder()
            .setWidth(expand())
            .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
            .addContent(text(text.heading, 13f, WOOD, bold = true, lines = 1))
            .addContent(LayoutElementBuilders.Spacer.Builder().setHeight(dp(6f)).build())
            .addContent(text(text.title, 17f, WHITE, bold = true, lines = 2))
            .addContent(LayoutElementBuilders.Spacer.Builder().setHeight(dp(6f)).build())
            .addContent(text(text.detail, 13f, GREY, bold = false, lines = 3))
            .build()
        val root = LayoutElementBuilders.Box.Builder()
            .setWidth(expand()).setHeight(expand())
            .setModifiers(
                ModifiersBuilders.Modifiers.Builder()
                    .setClickable(open)
                    .setPadding(ModifiersBuilders.Padding.Builder().setStart(dp(20f)).setEnd(dp(20f)).build())
                    .build(),
            )
            .addContent(column)
            .build()
        val tile = TileBuilders.Tile.Builder()
            .setResourcesVersion(RESOURCES)
            .setFreshnessIntervalMillis(0)
            .setTileTimeline(TimelineBuilders.Timeline.fromLayoutElement(root))
            .build()
        return Immediate(tile)
    }

    override fun onTileResourcesRequest(requestParams: RequestBuilders.ResourcesRequest): ListenableFuture<ResourceBuilders.Resources> =
        Immediate(ResourceBuilders.Resources.Builder().setVersion(RESOURCES).build())

    private fun text(value: String, size: Float, color: Int, bold: Boolean, lines: Int) =
        LayoutElementBuilders.Text.Builder()
            .setText(value)
            .setMaxLines(lines)
            .setMultilineAlignment(LayoutElementBuilders.TEXT_ALIGN_CENTER)
            .setFontStyle(
                LayoutElementBuilders.FontStyle.Builder()
                    .setSize(sp(size))
                    .setColor(argb(color))
                    .setWeight(if (bold) LayoutElementBuilders.FONT_WEIGHT_BOLD else LayoutElementBuilders.FONT_WEIGHT_NORMAL)
                    .build(),
            )
            .build()

    private companion object {
        const val RESOURCES = "1"
        const val WOOD = 0xFFE0BE94.toInt()
        const val WHITE = 0xFFFFFFFF.toInt()
        const val GREY = 0xFFC9C3BA.toInt()
    }
}

/** An already-finished future (the tile is worked out straight away, from what's saved on the watch). */
private class Immediate<T>(private val value: T) : ListenableFuture<T> {
    override fun addListener(listener: Runnable, executor: Executor) = executor.execute(listener)
    override fun cancel(mayInterruptIfRunning: Boolean) = false
    override fun isCancelled() = false
    override fun isDone() = true
    override fun get(): T = value
    override fun get(timeout: Long, unit: TimeUnit): T = value
}
