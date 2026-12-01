package com.woodimension.studio.cloud

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.storage.FirebaseStorage
import com.woodimension.shared.CloudConfig
import com.woodimension.shared.CloudEnvironment
import com.woodimension.shared.CloudFunctions

/**
 * Studio's connection to Firebase, created by hand from a [CloudConfig] instead of by the
 * google-services plugin. That keeps the choice explicit: a debug build can only ever reach the
 * local emulators (a `demo-` project id can't reach a real project), and a release build
 * without a configured project doesn't start Firebase at all.
 */
class StudioCloud(context: Context, val config: CloudConfig) {
    /** False when this build has no backend to talk to (a release build before a project exists). */
    val isAvailable: Boolean = config.isConfigured

    private val app: FirebaseApp? = if (isAvailable) start(context) else null

    val auth: FirebaseAuth get() = FirebaseAuth.getInstance(requireNotNull(app) { "No backend configured" })
    val firestore: FirebaseFirestore get() = FirebaseFirestore.getInstance(requireNotNull(app) { "No backend configured" })
    val functions: FirebaseFunctions
        get() = FirebaseFunctions.getInstance(requireNotNull(app) { "No backend configured" }, CloudFunctions.FUNCTIONS_REGION)

    val storage: FirebaseStorage get() = FirebaseStorage.getInstance(requireNotNull(app) { "No backend configured" })

    /** A short label for the screen: where the data comes from. */
    val environmentLabel: String
        get() = when (config.environment) {
            CloudEnvironment.Emulator -> "Emulator (local test data)"
            CloudEnvironment.Production -> "Live"
            CloudEnvironment.Demo -> "Demo"
        }

    private fun start(context: Context): FirebaseApp {
        val options = FirebaseOptions.Builder()
            .setProjectId(config.projectId)
            .setApplicationId(config.applicationId)
            .setApiKey(config.apiKey)
            .build()
        val firebase = FirebaseApp.getApps(context).firstOrNull() ?: FirebaseApp.initializeApp(context, options)
        if (config.environment == CloudEnvironment.Emulator) {
            // Must happen before the first use of each service.
            FirebaseAuth.getInstance(firebase).useEmulator(config.emulatorHost, CloudConfig.AUTH_PORT)
            FirebaseFirestore.getInstance(firebase).useEmulator(config.emulatorHost, CloudConfig.FIRESTORE_PORT)
            FirebaseFunctions.getInstance(firebase, CloudFunctions.FUNCTIONS_REGION).useEmulator(config.emulatorHost, CloudConfig.FUNCTIONS_PORT)
            FirebaseStorage.getInstance(firebase).useEmulator(config.emulatorHost, CloudConfig.STORAGE_PORT)
        }
        return firebase
    }
}
