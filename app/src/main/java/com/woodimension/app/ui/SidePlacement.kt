package com.woodimension.app.ui

import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Surface
import android.view.View
import android.view.WindowManager
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView

/**
 * Which edge the side pill sits on in landscape: the edge with the camera cutout, so the pill
 * sits beside the camera whichever way the phone is turned.
 *
 * - Turned left (top of the phone to the left): camera on the left, pill on the left.
 * - Turned right: camera on the right, pill on the right.
 *
 * The cutout's reported position is used first. Phones without a cutout fall back to the
 * display rotation, and anything unknown uses the left, the main side.
 */
@Composable
internal fun rememberSidePillOnRight(): Boolean {
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    // Reading the insets here recomposes when they change, including a direct 180° flip from
    // one landscape to the other (which doesn't restart the activity).
    val cutout = rememberDisplayCutout()
    val left = cutout.getLeft(density, direction)
    val right = cutout.getRight(density, direction)
    val rotation = rememberDisplayRotation()
    return when {
        right > left -> true
        left > right -> false
        else -> rotation == Surface.ROTATION_270
    }
}

/** The display's current rotation, kept up to date even when the activity isn't recreated. */
@Composable
private fun rememberDisplayRotation(): Int {
    val context = LocalContext.current
    val view = LocalView.current
    var rotation by remember { mutableIntStateOf(view.display?.rotation ?: Surface.ROTATION_0) }
    DisposableEffect(context, view) {
        val displays = context.getSystemService(DisplayManager::class.java)
        val listener = object : DisplayManager.DisplayListener {
            override fun onDisplayChanged(displayId: Int) {
                val display = view.display ?: return
                if (display.displayId == displayId) rotation = display.rotation
            }
            override fun onDisplayAdded(displayId: Int) = Unit
            override fun onDisplayRemoved(displayId: Int) = Unit
        }
        displays?.registerDisplayListener(listener, Handler(Looper.getMainLooper()))
        onDispose { displays?.unregisterDisplayListener(listener) }
    }
    return rotation
}

/**
 * The camera cutout as window insets, for keeping the bars clear of it.
 *
 * The system's own cutout insets are used first. Some phones (Samsung's "Hide camera cutout"
 * turned off for an app, for one) let the app draw under the camera yet report no cutout inset,
 * so the cutout is also read from the display itself, and counted only where this window really
 * reaches over it. With the cutout hidden the window starts beside it, so nothing is added.
 */
@Composable
internal fun rememberDisplayCutout(): WindowInsets {
    val view = LocalView.current
    val density = LocalDensity.current
    val rotation = rememberDisplayRotation()
    var overlap by remember { mutableStateOf(0 to 0) }
    DisposableEffect(view, rotation) {
        fun update() { overlap = cutoutOverlap(view) }
        update()
        val listener = View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> update() }
        view.addOnLayoutChangeListener(listener)
        onDispose { view.removeOnLayoutChangeListener(listener) }
    }
    val fromDisplay = remember(overlap, density) {
        with(density) { WindowInsets(left = overlap.first.toDp(), right = overlap.second.toDp()) }
    }
    return WindowInsets.displayCutout.union(fromDisplay)
}

/** How far, in pixels, this window's left and right edges sit under the display's camera cutout. */
private fun cutoutOverlap(view: View): Pair<Int, Int> {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || view.width == 0) return 0 to 0
    val cutout = view.display?.cutout ?: return 0 to 0
    val displayWidth = view.context.getSystemService(WindowManager::class.java)?.currentWindowMetrics?.bounds?.width() ?: return 0 to 0
    val location = IntArray(2).also { view.getLocationOnScreen(it) }
    val windowLeft = location[0]
    val windowRight = location[0] + view.width
    var left = 0
    var right = 0
    cutout.boundingRects.forEach { rect ->
        if (rect.left <= 0) left = maxOf(left, rect.right - windowLeft)
        if (rect.right >= displayWidth) right = maxOf(right, windowRight - rect.left)
    }
    return left.coerceAtLeast(0) to right.coerceAtLeast(0)
}
