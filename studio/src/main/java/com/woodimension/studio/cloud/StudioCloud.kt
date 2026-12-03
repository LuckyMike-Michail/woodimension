package com.woodimension.studio.cloud

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.storage.FirebaseStorage
import com.woodimension.shared.CloudConfig
import com.woodimension.shared.CloudEnvironment
import com.woodimension.shared.CloudFunctions
import kotlinx.coroutines.tasks.await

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

    /**
     * App Check for the live project. Studio is sideloaded, so it uses the debug provider: the first run makes a random
     * secret that stays on this phone, and the owner adds it once in the Firebase console (App Check > Studio app >
     * Manage debug tokens). Only staff calls ever enforce it; customer apps never use App Check.
     */
    val usesAppCheck: Boolean = app != null && config.environment == CloudEnvironment.Production

    /** True if this phone can get an App Check token now (its secret has been registered). */
    suspend fun appCheckWorks(): Result<Unit> = runCatching {
        check(usesAppCheck) { "App Check is only used with the live project." }
        FirebaseAppCheck.getInstance(requireNotNull(app)).getAppCheckToken(false).await()
        Unit
    }

    /**
     * This phone's App Check debug secret, to register in the console. The library keeps it in its own private
     * preferences file; it never leaves the phone unless the owner copies it. Null if there isn't one yet.
     */
    fun appCheckSecret(context: Context): String? {
        if (!usesAppCheck) return null
        val dir = java.io.File(context.applicationInfo.dataDir, "shared_prefs")
        val files = dir.listFiles { f -> f.name.contains("appcheck", ignoreCase = true) }.orEmpty()
        for (f in files) {
            val prefs = context.getSharedPreferences(f.name.removeSuffix(".xml"), Context.MODE_PRIVATE)
            prefs.all.entries.firstOrNull { it.key.contains("SECRET", ignoreCase = true) }?.let { return it.value as? String }
        }
        return null
    }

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
        if (config.environment == CloudEnvironment.Production) {
            FirebaseAppCheck.getInstance(firebase).installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
        }
        return firebase
    }
}
