package com.woodimension.app

import com.woodimension.app.data.model.ExperimentalSettings
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeShockwaveSettingTest {
    @Test
    fun offByDefaultAndNeedsExperimentsAllowed() {
        assertFalse(ExperimentalSettings().themeShockwaveOn)
        // Switched on but experiments not allowed: still off.
        assertFalse(ExperimentalSettings(enabled = false, themeShockwave = true).themeShockwaveOn)
        assertTrue(ExperimentalSettings(enabled = true, themeShockwave = true).themeShockwaveOn)
        // Allowed but this one not chosen: off.
        assertFalse(ExperimentalSettings(enabled = true, themeShockwave = false).themeShockwaveOn)
    }
}
