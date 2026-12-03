package com.woodimension.studio

import android.app.Application
import com.woodimension.shared.CloudConfig
import com.woodimension.shared.CloudEnvironment
import com.woodimension.studio.auth.AdminAuthRepository
import com.woodimension.studio.cloud.StudioCloud
import com.woodimension.studio.ui.StudioSettings

/** The backend this build of Studio talks to. Debug: the local emulators. Release: not set up until a project exists. */
object StudioConfig {
    val cloud: CloudConfig = if (BuildConfig.USE_EMULATOR) {
        CloudConfig.emulator(host = BuildConfig.EMULATOR_HOST)
    } else {
        CloudConfig(
            environment = CloudEnvironment.Production,
            projectId = BuildConfig.FIREBASE_PROJECT_ID,
            applicationId = BuildConfig.FIREBASE_APP_ID,
            apiKey = BuildConfig.FIREBASE_API_KEY,
        )
    }

    /** Public client id for the owner's Google sign-in; blank until a Firebase project exists. */
    val googleWebClientId: String = BuildConfig.GOOGLE_WEB_CLIENT_ID
}

class StudioApplication : Application() {
    lateinit var cloud: StudioCloud
        private set
    lateinit var auth: AdminAuthRepository
        private set
    lateinit var settings: StudioSettings
        private set
    lateinit var lock: com.woodimension.studio.lock.AppLock
        private set

    override fun onCreate() {
        super.onCreate()
        cloud = StudioCloud(this, StudioConfig.cloud)
        auth = AdminAuthRepository(cloud, StudioConfig.googleWebClientId)
        settings = StudioSettings(this)
        lock = com.woodimension.studio.lock.AppLock(this)
    }
}
