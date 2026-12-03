package com.woodimension.app.data.cloud

import android.content.Context
import com.google.android.gms.tasks.Task
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.functions.FirebaseFunctions
import com.woodimension.app.BuildConfig
import com.woodimension.app.data.remote.OrderService
import com.woodimension.shared.CloudConfig
import com.woodimension.shared.CloudEnvironment
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Debug and release builds (demo builds have a stub instead, with no Firebase code at all).
 *
 * - **Debug:** the local Firebase emulators on the developer's PC (backend/). A `demo-` project id can never reach a real project.
 * - **Release:** Woodimension's real Firebase project, but only if `app/firebase.properties` was filled in when the app was built.
 *   Otherwise the build has no online service and behaves exactly as it always did.
 */
object CloudBootstrap {
    @Volatile private var identity: FirebaseGuestIdentity? = null

    /** Where this build's backend is. */
    val config: CloudConfig by lazy {
        if (BuildConfig.DEBUG) {
            CloudConfig.emulator()
        } else {
            CloudConfig(CloudEnvironment.Production, BuildConfig.FIREBASE_PROJECT_ID, BuildConfig.FIREBASE_APP_ID, BuildConfig.FIREBASE_API_KEY)
        }
    }

    fun identity(context: Context, config: CloudConfig = this.config): CloudIdentity {
        if (!config.isConfigured) return NotConnectedIdentity
        return identity ?: synchronized(this) { identity ?: FirebaseGuestIdentity(context.applicationContext, config).also { identity = it } }
    }

    /** The Firestore for the guest's app, for tests and later screens. */
    fun firestore(context: Context): FirebaseFirestore = (identity(context) as FirebaseGuestIdentity).firestore

    /** The published products from the backend; null when this build has none. */
    fun productSource(context: Context): com.woodimension.app.data.repository.ProductSource? =
        (identity(context) as? FirebaseGuestIdentity)?.let { FirestoreProductSource(it) }

    /** Sends requests to, and reads orders from, the backend; null when this build has none. */
    fun orderService(context: Context): OrderService? = (identity(context) as? FirebaseGuestIdentity)?.let { FirebaseOrderService(it) }

    /** The published news posts; null when this build has none. */
    fun newsSource(context: Context): com.woodimension.app.data.repository.NewsSource? =
        (identity(context) as? FirebaseGuestIdentity)?.let { FirestoreNewsSource(it) }

    /** The staff switches and version notice; null when this build has none. */
    fun settingsSource(context: Context): com.woodimension.app.data.repository.RemoteSettingsSource? =
        (identity(context) as? FirebaseGuestIdentity)?.let { FirestoreSettingsSource(it) }

    /** The Labs projects staff published; null when this build has none. */
    fun labsSource(context: Context): com.woodimension.app.data.repository.NewsSource? =
        (identity(context) as? FirebaseGuestIdentity)?.let { FirestoreLabsSource(it) }

    /** Community polls from the backend; null when this build has none. */
    fun pollService(context: Context): com.woodimension.app.data.remote.PollService? =
        (identity(context) as? FirebaseGuestIdentity)?.let { FirebasePollService(it) }

    /** Checks and claims certificate codes on the server; null when this build has no server. */
    fun codeVerifier(context: Context): com.woodimension.app.data.repository.ProductCodeVerifier? =
        (identity(context) as? FirebaseGuestIdentity)?.let { FirebaseProductCodeVerifier(it) }

    /** Giving pieces to someone else; null when this build has no server. */
    fun transferService(context: Context): com.woodimension.app.data.remote.TransferService? =
        (identity(context) as? FirebaseGuestIdentity)?.let { FirebaseTransferService(it) }

    /** Messages to Woodimension (optional, only what the customer types); null when this build has none. */
    fun supportService(context: Context): com.woodimension.app.data.remote.SupportService? =
        (identity(context) as? FirebaseGuestIdentity)?.let { FirebaseSupportService(it) }

    /** Push messages; null when this build has none. */
    fun pushRegistrar(context: Context): com.woodimension.app.data.remote.PushRegistrar? =
        (identity(context) as? FirebaseGuestIdentity)?.let { FcmPushRegistrar(it, config.environment) }
}

class FirebaseGuestIdentity(context: Context, private val config: CloudConfig) : CloudIdentity {
    internal val app: FirebaseApp = run {
        // The default Firebase app: push messaging only works with that one.
        val existing = FirebaseApp.getApps(context).firstOrNull { it.name == FirebaseApp.DEFAULT_APP_NAME }
        existing ?: FirebaseApp.initializeApp(
            context,
            FirebaseOptions.Builder()
                .setProjectId(config.projectId)
                .setApplicationId(config.applicationId)
                .setApiKey(config.apiKey)
                // Push messages need the project number, which is the second part of the app id (1:<number>:android:<hex>).
                .setGcmSenderId(config.applicationId.split(":").getOrNull(1).orEmpty())
                .build(),
        ).also {
            if (config.environment == CloudEnvironment.Emulator) {
                // Must happen before the first use of each service.
                FirebaseAuth.getInstance(it).useEmulator(config.emulatorHost, CloudConfig.AUTH_PORT)
                FirebaseFirestore.getInstance(it).useEmulator(config.emulatorHost, CloudConfig.FIRESTORE_PORT)
                FirebaseFunctions.getInstance(it, com.woodimension.shared.CloudFunctions.FUNCTIONS_REGION).useEmulator(config.emulatorHost, CloudConfig.FUNCTIONS_PORT)
            }
        }
    }

    val auth: FirebaseAuth get() = FirebaseAuth.getInstance(app)
    val firestore: FirebaseFirestore get() = FirebaseFirestore.getInstance(app)

    override val isAvailable: Boolean = config.isConfigured

    private val _state = MutableStateFlow(initialState())
    override val state: StateFlow<GuestState> = _state.asStateFlow()

    private fun initialState(): GuestState =
        auth.currentUser?.takeIf { it.isAnonymous }?.let { GuestState.Guest(it.uid) } ?: GuestState.SignedOut

    override suspend fun ensureGuest(): GuestState {
        val current = auth.currentUser
        if (current != null) return GuestState.Guest(current.uid).also { _state.value = it }
        return try {
            val result = auth.signInAnonymously().await()
            GuestState.Guest(requireNotNull(result.user).uid)
        } catch (e: Exception) {
            GuestState.Failed(e.message?.take(160) ?: "Couldn't sign in as a guest.")
        }.also { _state.value = it }
    }

    override fun signOut() {
        auth.signOut()
        _state.value = GuestState.SignedOut
    }

    private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { c ->
        addOnSuccessListener { c.resume(it) }
        addOnFailureListener { c.resumeWithException(it) }
        addOnCanceledListener { c.cancel() }
    }
}
