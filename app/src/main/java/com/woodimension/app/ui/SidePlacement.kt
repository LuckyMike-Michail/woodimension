package com.woodimension.app.ui

import android.hardware.display.DisplayManager
import android.os.Handler
import android.os.Looper
import android.view.Surface
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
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
    val cutout = WindowInsets.displayCutout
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
