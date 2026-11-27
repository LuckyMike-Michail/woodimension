package com.woodimension.app

import android.app.Application
import com.woodimension.app.data.diagnostics.AppErrorLog

class WoodimensionApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        // Keeps a sanitised, on-device record of errors and the last crash for the optional
        // diagnostics report. Nothing is sent anywhere.
        AppErrorLog.init(this)
        container = AppContainer(this)
    }
}
