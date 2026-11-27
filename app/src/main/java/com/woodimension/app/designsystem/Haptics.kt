package com.woodimension.app.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

/** User setting: whether subtle haptic feedback is enabled. */
val LocalHapticsEnabled = staticCompositionLocalOf { true }

/** Small wrapper so every screen uses the same, subtle haptic vocabulary. */
class WoodHaptics(private val feedback: HapticFeedback, private val enabled: Boolean) {
    fun click() = perform(HapticFeedbackType.ContextClick)
    fun tick() = perform(HapticFeedbackType.SegmentTick)
    fun confirm() = perform(HapticFeedbackType.Confirm)
    fun reject() = perform(HapticFeedbackType.Reject)
    fun toggle(on: Boolean) = perform(if (on) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)

    private fun perform(type: HapticFeedbackType) {
        if (enabled) feedback.performHapticFeedback(type)
    }
}

@Composable
fun rememberWoodHaptics(): WoodHaptics {
    val feedback = LocalHapticFeedback.current
    val enabled = LocalHapticsEnabled.current
    return remember(feedback, enabled) { WoodHaptics(feedback, enabled) }
}
