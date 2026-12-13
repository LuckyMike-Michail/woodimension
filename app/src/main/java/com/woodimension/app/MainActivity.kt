package com.woodimension.app

import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.ViewTreeObserver
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import com.woodimension.app.ui.onboarding.OnboardingScreen
import com.woodimension.app.designsystem.component.AmbientMotionHost
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.woodimension.app.ui.ThemeShockwave
import com.woodimension.app.ui.ThemeShockwaveHost
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.woodimension.app.data.model.ThemeMode
import com.woodimension.app.designsystem.LocalHapticsEnabled
import com.woodimension.app.designsystem.theme.ButtonBorderWidths
import com.woodimension.app.designsystem.theme.FrameRateLimit
import com.woodimension.app.designsystem.theme.WoodimensionTheme
import com.woodimension.app.designsystem.theme.rememberSystemAnimationsOff
import com.woodimension.app.ui.AppViewModel
import com.woodimension.app.ui.AppViewModelProvider
import com.woodimension.app.ui.WoodimensionApp

class MainActivity : ComponentActivity() {
    /** A screen to open, from a notification that was tapped (a navigation route). */
    private val pendingRoute = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        pendingRoute.value = routeFor(intent)
    }

    /** A notification names its screen; a passport tag (or its link) opens that piece's passport. */
    private fun routeFor(intent: android.content.Intent?): String? {
        intent ?: return null
        intent.getStringExtra(EXTRA_ROUTE)?.let { return it }
        // The watch's "Open on phone": a Shop product, or a design to carry on with in Creative Studio.
        when (val open = com.woodimension.shared.watch.WatchLink.parseOpen(intent.dataString)) {
            is com.woodimension.shared.watch.OpenOnPhone.Product -> return com.woodimension.app.ui.navigation.Routes.product(open.id)
            is com.woodimension.shared.watch.OpenOnPhone.Design -> return com.woodimension.app.ui.navigation.Routes.studio(designId = open.id)
            null -> Unit
        }
        val serial = com.woodimension.shared.PassportTag.serialFrom(intent.dataString) ?: tagUri(intent)?.let(com.woodimension.shared.PassportTag::serialFrom)
        return serial?.let { com.woodimension.app.ui.navigation.Routes.tag(it) }
    }

    /** The link inside a tag's message, when Android hands over the message rather than the link. */
    private fun tagUri(intent: android.content.Intent): String? = runCatching {
        @Suppress("DEPRECATION")
        val messages = intent.getParcelableArrayExtra(android.nfc.NfcAdapter.EXTRA_NDEF_MESSAGES)
        messages?.filterIsInstance<android.nfc.NdefMessage>()?.flatMap { it.records.toList() }?.firstNotNullOfOrNull { it.toUri()?.toString() }
    }.getOrNull()

    private val appViewModel: AppViewModel by viewModels { AppViewModelProvider.Factory }

    /** True on a fresh install that has never been updated (install time = last update time). */
    private val isFreshInstall: Boolean by lazy {
        runCatching {
            val info = packageManager.getPackageInfo(packageName, 0)
            info.firstInstallTime == info.lastUpdateTime
        }.getOrDefault(false)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) pendingRoute.value = routeFor(intent)
        appViewModel.settlePerformanceMode(isFreshInstall)

        // Hold the first frame until saved settings have loaded (a few milliseconds), so the
        // app never flashes the default theme, colours or text size before switching to yours.
        val content = findViewById<View>(android.R.id.content)
        content.viewTreeObserver.addOnPreDrawListener(
            object : ViewTreeObserver.OnPreDrawListener {
                override fun onPreDraw(): Boolean {
                    if (appViewModel.preferences.value == null) return false
                    content.viewTreeObserver.removeOnPreDrawListener(this)
                    return true
                }
            },
        )

        setContent {
            val loaded by appViewModel.preferences.collectAsStateWithLifecycle()
            val prefs = loaded ?: return@setContent
            val targetDark = when (prefs.themeMode) {
                ThemeMode.System -> isSystemInDarkTheme()
                ThemeMode.Light -> false
                ThemeMode.Dark -> true
            }
            val reducedMotion = prefs.reducedMotion || rememberSystemAnimationsOff()

            // The theme that's showing. It follows the setting straight away, except for the
            // experimental theme switch effect, which plays first and then switches it.
            val shockwave = remember { ThemeShockwave() }
            var darkTheme by remember { mutableStateOf(targetDark) }
            val shockwaveOn = prefs.experimental.themeShockwaveOn && !reducedMotion
            LaunchedEffect(targetDark) {
                if (targetDark == darkTheme) return@LaunchedEffect
                if (shockwaveOn) {
                    shockwave.play(window, towardDark = targetDark) { darkTheme = targetDark }
                } else {
                    darkTheme = targetDark
                }
            }

            // Keep status/navigation bar icons readable when the in-app theme differs from the system.
            val pureBlack = darkTheme && prefs.oledBlack
            DisposableEffect(darkTheme, pureBlack) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme },
                    navigationBarStyle = SystemBarStyle.auto(LightScrim, if (pureBlack) BlackScrim else DarkScrim) { darkTheme },
                )
                onDispose { }
            }

            WoodimensionTheme(
                darkTheme = darkTheme,
                colorTheme = prefs.colorTheme,
                customMain = ComposeColor(prefs.customMainColor),
                customAccent = ComposeColor(prefs.customAccentColor),
                highContrast = prefs.highContrast,
                // The in-app setting, or the system's "Remove animations" accessibility setting.
                reducedMotion = reducedMotion,
                textScale = prefs.textScale.factor,
                pureBlack = prefs.oledBlack,
                buttonBorderWidth = if (prefs.buttonBorders) ButtonBorderWidths[prefs.buttonBorderLevel] else null,
                highlightLevel = prefs.highlightLevel,
                performanceMode = prefs.performanceMode,
                pillAnimation = prefs.pillAnimation,
                animationStrength = prefs.animationStrength,
                pageTransition = prefs.pageTransition,
                appFont = prefs.appFont,
                boldText = prefs.boldText,
            ) {
            ThemeShockwaveHost(shockwave) {
                // Quality: the screen's full rate; Default: 60 fps; Performance: 30 fps.
                FrameRateLimit(prefs.performanceMode) {
                CompositionLocalProvider(
                    LocalHapticsEnabled provides prefs.hapticsEnabled,
                    com.woodimension.app.designsystem.LocalMeasurementUnit provides prefs.measurementUnit,
                ) {
                    // Updating from an earlier version: no introduction, and remember that.
                    LaunchedEffect(prefs.onboardingCompleted) {
                        if (prefs.onboardingCompleted == null && !isFreshInstall) appViewModel.completeOnboarding()
                    }
                    val showIntroduction = AppViewModel.shouldShowIntroduction(prefs.onboardingCompleted, isFreshInstall)
                    AnimatedContent(
                        targetState = showIntroduction,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "introduction",
                    ) { introduction ->
                        if (introduction) {
                            // The tour's decorative motion pauses when idle, as in the rest of the app.
                            AmbientMotionHost {
                                OnboardingScreen(onFinish = { appViewModel.completeOnboarding(offerTour = true) }, staged = true)
                            }
                        } else {
                            val route by pendingRoute.collectAsStateWithLifecycle()
                            WoodimensionApp(
                                openRoute = route,
                                onRouteOpened = { pendingRoute.value = null },
                                unlockEvents = appViewModel.unlockEvents,
                                navBarStyle = prefs.navBarStyle,
                                landscapeNavPosition = prefs.landscapeNavPosition,
                                sidePillEnd = prefs.sidePillEnd,
                                showLabels = prefs.navLabels,
                                swipeTabs = prefs.swipeTabs,
                                fadingBars = prefs.experimental.fadingBarsOn,
                            )
                        }
                    }
                }
                }
            }
            }
        }
    }

    companion object {
        /** Extra on a notification's intent naming the screen to open. */
        const val EXTRA_ROUTE = "woodimension.route"

        private val LightScrim = Color.argb(0xE6, 0xFA, 0xF0, 0xE2)
        private val DarkScrim = Color.argb(0x80, 0x1B, 0x13, 0x0E)
        private val BlackScrim = Color.argb(0x99, 0x00, 0x00, 0x00)
    }
}
