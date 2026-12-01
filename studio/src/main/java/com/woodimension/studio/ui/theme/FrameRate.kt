package com.woodimension.studio.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.view.Display
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.preferredFrameRate
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * The highest frame rate each mode draws at: Quality uses the screen's full rate (120 or 90 Hz
 * on fast screens), Default 60 fps and Performance 30 fps. Null means no limit.
 */
val StudioPerformance.frameRateLimit: Float?
    get() = when (this) {
        StudioPerformance.Quality -> null
        StudioPerformance.Balanced -> 60f
        StudioPerformance.Performance -> 30f
    }

/**
 * Holds the app to [StudioPerformance.frameRateLimit] while it's on screen:
 * - the screen is switched to its 60 Hz mode (any Android version), so Default never goes faster;
 * - on Android 15 and newer the app also asks to draw at exactly the limit, which lets
 *   Performance run at 30 fps on a 60 Hz screen, and touches no longer boost the rate.
 * The phone's own settings (power saving, "Motion smoothness") can still lower it further.
 */
@Composable
fun FrameRateLimit(mode: StudioPerformance, content: @Composable () -> Unit) {
    val view = LocalView.current
    val limit = mode.frameRateLimit
    DisposableEffect(view, limit) {
        val window = view.context.findActivity()?.window
        if (window != null) {
            val attrs = window.attributes
            attrs.preferredDisplayModeId = if (limit == null) 0 else view.display?.modeFor(limit) ?: 0
            attrs.preferredRefreshRate = limit ?: 0f
            window.attributes = attrs
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                window.setFrameRateBoostOnTouchEnabled(limit == null)
            }
        }
        onDispose { }
    }
    val limited = limit != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM
    Box(if (limited) Modifier.fillMaxSize().preferredFrameRate(limit!!) else Modifier.fillMaxSize()) {
        content()
    }
}

/**
 * The slowest screen mode, at the current resolution, whose refresh rate is a whole multiple
 * of [fps] (60 Hz for both 60 and 30 fps, so every frame lasts the same time). Null if none.
 */
private fun Display.modeFor(fps: Float): Int? {
    val current = mode
    return supportedModes
        .filter { it.physicalWidth == current.physicalWidth && it.physicalHeight == current.physicalHeight }
        .filter { it.refreshRate >= fps - 0.5f && abs(it.refreshRate / fps - (it.refreshRate / fps).roundToInt()) < 0.02f }
        .minByOrNull { it.refreshRate }
        ?.modeId
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/** How much visual work Studio does (Settings › Performance): the same three modes as the customer app. */
enum class StudioPerformance(val label: String, val description: String) {
    Quality("Quality", "Every effect at the screen's full refresh rate."),
    Balanced("Balanced", "Every effect, held to 60 frames a second to save battery."),
    Performance("Performance", "Held to 30 frames a second, with motion turned down."),
}
