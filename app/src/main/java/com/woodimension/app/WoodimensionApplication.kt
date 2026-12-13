package com.woodimension.app

import android.app.Application
import com.woodimension.app.data.diagnostics.AppErrorLog
import com.woodimension.app.data.notifications.ForegroundTracker

class WoodimensionApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        // Keeps a sanitised, on-device record of errors and the last crash for the optional
        // diagnostics report. Nothing is sent anywhere.
        AppErrorLog.init(this)
        val foreground = ForegroundTracker()
        registerActivityLifecycleCallbacks(foreground)
        container = AppContainer(this, foreground)
        container.start()
    }

    /** The system turned dark mode on or off: a watch matching the phone follows. */
    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        if (::container.isInitialized) container.systemDark.value = AppContainer.isNight(newConfig)
    }
}
