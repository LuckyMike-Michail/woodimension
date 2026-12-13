package com.woodimension.wear

import android.content.Context
import androidx.compose.ui.graphics.toArgb
import androidx.wear.protolayout.ActionBuilders
import androidx.wear.protolayout.DimensionBuilders.expand
import androidx.wear.protolayout.LayoutElementBuilders
import androidx.wear.protolayout.ResourceBuilders
import androidx.wear.protolayout.TimelineBuilders
import androidx.wear.protolayout.material3.ColorScheme
import androidx.wear.protolayout.material3.Typography
import androidx.wear.protolayout.material3.materialScope
import androidx.wear.protolayout.material3.primaryLayout
import androidx.wear.protolayout.material3.segmentedCircularProgressIndicator
import androidx.wear.protolayout.material3.text
import androidx.wear.protolayout.material3.textEdgeButton
import androidx.wear.protolayout.modifiers.clickable
import androidx.wear.protolayout.types.argb
import androidx.wear.protolayout.types.layoutString
import androidx.wear.tiles.RequestBuilders
import androidx.wear.tiles.TileBuilders
import androidx.wear.tiles.TileService
import com.google.common.util.concurrent.ListenableFuture
import com.woodimension.shared.watch.WatchOrderGroup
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

/**
 * The watch tile: your latest order, with its progress as a ring around the edge, and a button that opens the
 * pickup code straight away when it's ready (otherwise it opens the app). Coloured like the app.
 */
class OrderTileService : TileService() {
    override fun onTileRequest(requestParams: RequestBuilders.TileRequest): ListenableFuture<TileBuilders.Tile> {
        val state = WatchStore.get(this).state.value
        val appearance = EffectiveAppearance.of(WatchSettingsStore.get(this).settings.value, state.snapshot?.appearance)
        val words = TileText.from(state)
        val order = state.snapshot?.headline
        val ready = order?.group == WatchOrderGroup.Ready && order.pickupCode != null
        val open = clickable(launch(this, pickup = false), id = "open")
        val button = clickable(launch(this, pickup = ready), id = if (ready) "pickup" else "openApp")

        val layout = materialScope(
            this, requestParams.deviceConfiguration,
            allowDynamicTheme = appearance.theme == WatchTheme.WatchFace,
            defaultColorScheme = tileColors(appearance),
        ) {
            val content = primaryLayout(
                titleSlot = { text(words.heading.layoutString) },
                mainSlot = {
                    LayoutElementBuilders.Column.Builder()
                        .setWidth(expand())
                        .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
                        .addContent(text(words.title.layoutString, typography = Typography.TITLE_MEDIUM, maxLines = 2))
                        .addContent(text(words.detail.layoutString, typography = Typography.BODY_SMALL, maxLines = 2))
                        .build()
                },
                bottomSlot = { textEdgeButton(onClick = button) { text((if (ready) "Pickup code" else "Open").layoutString) } },
                onClick = open,
            )
            if (order == null) content else {
                // The order's stages as a segmented ring around the edge of the screen.
                LayoutElementBuilders.Box.Builder().setWidth(expand()).setHeight(expand())
                    .addContent(content)
                    .addContent(segmentedCircularProgressIndicator(
                        segmentCount = order.steps.coerceAtLeast(1), staticProgress = order.step / order.steps.coerceAtLeast(1).toFloat(),
                        startAngleDegrees = -150f, endAngleDegrees = 150f, strokeWidth = 5f,
                        // The default colours are for a ring on a coloured card; on the tile's black background they
                        // vanished. Done steps in the accent colour, the rest a faint track.
                        colors = androidx.wear.protolayout.material3.ProgressIndicatorColors(
                            indicatorColor = colorScheme.primary,
                            trackColor = colorScheme.surfaceContainerHigh,
                        ),
                    ))
                    .build()
            }
        }
        val tile = TileBuilders.Tile.Builder()
            .setResourcesVersion(RESOURCES)
            .setFreshnessIntervalMillis(0)
            .setTileTimeline(TimelineBuilders.Timeline.fromLayoutElement(layout))
            .build()
        return Immediate(tile)
    }

    override fun onTileResourcesRequest(requestParams: RequestBuilders.ResourcesRequest): ListenableFuture<ResourceBuilders.Resources> =
        Immediate(ResourceBuilders.Resources.Builder().setVersion(RESOURCES).build())

    private companion object {
        const val RESOURCES = "2"
    }
}

/** Opens the app, or (with [pickup]) straight to the pickup code. */
fun launch(context: Context, pickup: Boolean): ActionBuilders.LaunchAction =
    ActionBuilders.LaunchAction.Builder().setAndroidActivity(
        ActionBuilders.AndroidActivity.Builder()
            .setPackageName(context.packageName)
            .setClassName(MainActivity::class.java.name)
            .apply {
                if (pickup) addKeyToExtraMapping(MainActivity.EXTRA_OPEN, ActionBuilders.AndroidStringExtra.Builder().setValue(MainActivity.OPEN_PICKUP).build())
            }
            .build(),
    ).build()

/** The app's theme colours for the tile. */
private fun tileColors(appearance: EffectiveAppearance): ColorScheme {
    val s = WatchPalettes.scheme(WatchPalettes.seeds(appearance.theme, appearance.customMain, appearance.customAccent), appearance.highContrast, appearance.highlight)
    return ColorScheme(
        primary = s.primary.toArgb().argb, primaryDim = s.primaryDim.toArgb().argb, primaryContainer = s.primaryContainer.toArgb().argb,
        onPrimary = s.onPrimary.toArgb().argb, onPrimaryContainer = s.onPrimaryContainer.toArgb().argb,
        secondary = s.secondary.toArgb().argb, secondaryDim = s.secondaryDim.toArgb().argb, secondaryContainer = s.secondaryContainer.toArgb().argb,
        onSecondary = s.onSecondary.toArgb().argb, onSecondaryContainer = s.onSecondaryContainer.toArgb().argb,
        tertiary = s.tertiary.toArgb().argb, tertiaryDim = s.tertiaryDim.toArgb().argb, tertiaryContainer = s.tertiaryContainer.toArgb().argb,
        onTertiary = s.onTertiary.toArgb().argb, onTertiaryContainer = s.onTertiaryContainer.toArgb().argb,
        surfaceContainerLow = s.surfaceContainerLow.toArgb().argb, surfaceContainer = s.surfaceContainer.toArgb().argb,
        surfaceContainerHigh = s.surfaceContainerHigh.toArgb().argb, onSurface = s.onSurface.toArgb().argb,
        onSurfaceVariant = s.onSurfaceVariant.toArgb().argb, outline = s.outline.toArgb().argb, outlineVariant = s.outlineVariant.toArgb().argb,
        background = s.background.toArgb().argb, onBackground = s.onBackground.toArgb().argb,
    )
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
