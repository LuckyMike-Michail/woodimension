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
                dynamicColour = app.settings.dynamicColour,
                reducedMotion = app.settings.reduceMotion || systemAnimationsOff,
            ) {
                StudioApp(viewModel = viewModel, cloud = app.cloud, settings = app.settings)
            }
        }
    }
}
