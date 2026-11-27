package com.woodimension.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Records the baseline profile by using the app the way people do: starting it, switching
 * between all five tabs, scrolling Home, Studio and Profile, and opening settings screens.
 * The code these journeys run is compiled ahead of time on users' phones.
 *
 * Runs against the demo app only (the plugin passes its package as "targetAppId").
 */
@RunWith(AndroidJUnit4::class)
@LargeTest
class BaselineProfileGenerator {

    @get:Rule
    val rule = BaselineProfileRule()

    private val tabs = listOf("Collection", "Studio", "Discover", "Profile", "Home")

    @Test
    fun generate() {
        val packageName = InstrumentationRegistry.getArguments().getString("targetAppId")
            ?: error("targetAppId not passed as an instrumentation argument")
        check(packageName.endsWith(".demo")) { "Only record on the demo app, not $packageName" }

        // Up to 6 rounds of the journey; stops early once 2 rounds in a row record the same profile.
        rule.collect(
            packageName = packageName,
            maxIterations = 6,
            stableIterations = 2,
            includeInStartupProfile = true,
        ) {
            pressHome()
            startActivityAndWait()
            device.waitForApp(packageName)

            // Tab switching, twice round, both directions.
            repeat(2) { tabs.forEach { device.openTab(it) } }
            tabs.reversed().forEach { device.openTab(it) }

            // Scrolling.
            device.openTab("Home")
            device.flingMain(Direction.DOWN)
            device.flingMain(Direction.UP)
            device.openTab("Studio")
            device.flingMain(Direction.DOWN)
            device.flingMain(Direction.UP)
            device.openTab("Profile")
            device.flingMain(Direction.DOWN)

            // Settings screens and back.
            device.openRow("Appearance")
            device.flingMain(Direction.DOWN)
            device.pressBack()
            Thread.sleep(800)
            device.openRow("Performance")
            device.pressBack()
            Thread.sleep(800)
            device.openTab("Home")
        }
    }
}

private fun UiDevice.waitForApp(packageName: String) {
    wait(Until.hasObject(By.pkg(packageName).depth(0)), 5_000)
    Thread.sleep(1_000)
}

// Waits are plain sleeps: UI Automator's "wait until idle / until the scroll ends" never gets
// its signal on some phones (the status bar keeps sending updates), so each wait would sit
// out its full timeout.

/** Taps a tab in the navigation bar by its name (shown as a label or announced to screen readers). */
private fun UiDevice.openTab(name: String) {
    val tab = findObject(By.text(name)) ?: findObject(By.desc(name)) ?: return
    tab.click()
    Thread.sleep(800) // let the screen change finish
}

/** Opens a settings row by its title, scrolling to it if needed. */
private fun UiDevice.openRow(title: String) {
    repeat(4) {
        findObject(By.text(title))?.let {
            it.click()
            Thread.sleep(800)
            return
        }
        flingMain(Direction.DOWN)
    }
}

/** Flings the screen's main scrolling list with a quick swipe through the middle of the screen. */
private fun UiDevice.flingMain(direction: Direction) {
    val x = displayWidth / 2
    val high = displayHeight / 4
    val low = displayHeight * 3 / 5
    // DOWN shows content further down, so the finger moves up the screen.
    if (direction == Direction.DOWN) swipe(x, low, x, high, 8) else swipe(x, high, x, low, 8)
    Thread.sleep(700)
}
