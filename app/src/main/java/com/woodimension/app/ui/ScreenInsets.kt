package com.woodimension.app.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.add
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Space taken at the bottom of the screen by the floating navigation pill (0 when the pill
 * isn't shown). Tab screens draw their content behind the pill, so they add this to their
 * bottom padding to make sure the last item can scroll clear of it.
 */
val LocalBottomBarInset = staticCompositionLocalOf { 0.dp }

/**
 * Height of the shared tab title bar ([TabTitleBar]) below the status bar. Tab screens start
 * their content below it; it scrolls underneath.
 */
val LocalTopBarInset = staticCompositionLocalOf { 0.dp }

/** Scaffold content insets for tab screens: system bars, the title bar and room for the floating pill. */
@Composable
fun tabScreenInsets(): WindowInsets =
    ScaffoldDefaults.contentWindowInsets.add(
        WindowInsets(top = LocalTopBarInset.current, bottom = LocalBottomBarInset.current),
    )

/** Height of the floating pill plus its bottom margin (above the system navigation bar). */
internal fun floatingBarSpace(showLabels: Boolean): Dp = floatingPillHeight(showLabels) + FloatingPillMargin
