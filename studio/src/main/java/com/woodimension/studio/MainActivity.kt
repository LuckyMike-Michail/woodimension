package com.woodimension.studio

import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.woodimension.studio.ui.StudioApp
import com.woodimension.studio.ui.StudioViewModel
import com.woodimension.studio.ui.theme.FrameRateLimit
import com.woodimension.studio.ui.theme.StudioPerformance
import com.woodimension.studio.ui.theme.StudioTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as StudioApplication
        setContent {
            val viewModel: StudioViewModel = viewModel(
                factory = viewModelFactory { initializer { StudioViewModel(app.cloud, app.auth) } },
            )
            // Reduce motion: Studio's own switch, or Android's "Remove animations".
            val systemAnimationsOff = Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
            StudioTheme(
                themeChoice = app.settings.theme,
                colorTheme = app.settings.colorTheme,
                customMain = androidx.compose.ui.graphics.Color(app.settings.customMain),
                customAccent = androidx.compose.ui.graphics.Color(app.settings.customAccent),
                highContrast = app.settings.highContrast,
                highlightLevel = app.settings.highlightLevel,
                buttonBorder = app.settings.buttonBorder,
                haptics = app.settings.haptics,
                pillLabels = app.settings.pillLabels,
                reducedMotion = app.settings.reduceMotion || app.settings.performance == StudioPerformance.Performance || systemAnimationsOff,
                pureBlack = app.settings.pureBlack,
                textSize = app.settings.textSize,
                font = app.settings.font,
                boldText = app.settings.boldText,
                pageTransition = app.settings.pageTransition,
                animationStrength = app.settings.animationStrength,
            ) {
                // Quality: the screen's full rate; Balanced: 60 fps; Performance: 30 fps.
                FrameRateLimit(app.settings.performance) {
                    StudioApp(viewModel = viewModel, cloud = app.cloud, settings = app.settings, lock = app.lock)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // With the fingerprint lock on, the recent-apps preview doesn't show what was on screen.
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            setRecentsScreenshotEnabled(!(application as StudioApplication).lock.enabled)
        }
    }

    override fun onStop() {
        super.onStop()
        // Leaving Studio (home, another app, screen off) locks it; turning the phone sideways doesn't.
        if (!isChangingConfigurations) (application as StudioApplication).lock.onLeftApp()
    }
}
