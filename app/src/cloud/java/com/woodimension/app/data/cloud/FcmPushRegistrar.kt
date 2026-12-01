package com.woodimension.app.data.cloud

import com.google.firebase.firestore.FieldValue
import com.google.firebase.messaging.FirebaseMessaging
import com.woodimension.app.data.model.NotificationCategory
import com.woodimension.app.data.model.NotificationPreferences
import com.woodimension.app.data.remote.PushRegistrar
import com.woodimension.shared.Collections
import com.woodimension.shared.CloudEnvironment

/**
 * Connects this phone to Woodimension's push messages, only for what the customer switched on (and only once Android's
 * notification permission is granted):
 *  - News and Polls: the phone joins or leaves a shared topic. Nothing identifies the customer.
 *  - Order updates: the phone's push address is saved under the customer's anonymous id, so an update on THEIR order can
 *    reach THEM. Switch the order categories off and it is deleted again.
 * Messages carry only a generic sentence; the app builds the notification itself, so each switch and the lock-screen
 * privacy still apply.
 */
class FcmPushRegistrar(private val identity: FirebaseGuestIdentity, environment: CloudEnvironment) : PushRegistrar {
    // The local emulators can't send push messages, so only the real project registers.
    override val isAvailable: Boolean = environment == CloudEnvironment.Production

    @Volatile private var lastSaved: String? = null

    override suspend fun sync(preferences: NotificationPreferences, permissionGranted: Boolean) {
        if (!isAvailable) return
        val messaging = FirebaseMessaging.getInstance()
        fun on(c: NotificationCategory) = permissionGranted && preferences.isOn(c)
        topic(messaging, "news", on(NotificationCategory.News))
        topic(messaging, "polls", on(NotificationCategory.Polls))

        val orderCategories = listOf(NotificationCategory.DesignApproval, NotificationCategory.ChangesRequested, NotificationCategory.Manufacturing, NotificationCategory.ReadyForCollection, NotificationCategory.Support)
        val wantOrders = orderCategories.any(::on)
        if (wantOrders) {
            val uid = (identity.ensureGuest() as? GuestState.Guest)?.uid ?: return
            val token = messaging.token.awaitTask()
            val key = "$uid:$token"
            if (lastSaved != key) {
                identity.firestore.collection(Collections.PUSH_TOKENS).document(uid)
                    .set(mapOf("token" to token, "updatedAt" to FieldValue.serverTimestamp())).awaitTask()
                lastSaved = key
            }
        } else if (lastSaved != null || identity.auth.currentUser != null) {
            identity.auth.currentUser?.uid?.let { uid ->
                runCatching { identity.firestore.collection(Collections.PUSH_TOKENS).document(uid).delete().awaitTask() }
            }
            lastSaved = null
        }
    }

    private suspend fun topic(messaging: FirebaseMessaging, name: String, subscribe: Boolean) {
        runCatching { if (subscribe) messaging.subscribeToTopic(name).awaitTask() else messaging.unsubscribeFromTopic(name).awaitTask() }
    }
}
