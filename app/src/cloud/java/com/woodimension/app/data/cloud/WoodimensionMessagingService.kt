package com.woodimension.app.data.cloud

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.woodimension.app.WoodimensionApplication
import com.woodimension.app.data.model.NotificationCategory
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first

/**
 * Receives Woodimension's data-only push messages and turns them into notifications through the same [Notifier] as every
 * other notification, so the customer's switches, Android's permission, the "not while the app is open" rule and the
 * lock-screen privacy for order details all apply. A message naming a category the app doesn't know is ignored.
 */
class WoodimensionMessagingService : FirebaseMessagingService() {
    override fun onMessageReceived(message: RemoteMessage) {
        val container = (applicationContext as WoodimensionApplication).container
        val data = message.data
        val category = NotificationCategory.fromKey(data["category"].orEmpty()) ?: return
        val title = data["title"]?.takeIf { it.isNotBlank() }?.take(80) ?: return
        val body = data["body"].orEmpty().take(140)
        val route = when (data["type"]) {
            "orders" -> data["orderId"]?.takeIf { it.matches(Regex("^WDO-[A-Z0-9]{4}-[A-Z0-9]{4}$")) }?.let { "order/$it" } ?: "orders"
            "news" -> "discover"
            "polls" -> "labs"
            "support" -> "support"
            else -> null
        }
        val prefs = runBlocking { container.preferences.preferences.first().notifications }
        container.notifier.show(category, prefs, title, body, route = route, notificationId = (data["id"] ?: data["orderId"] ?: title).hashCode(), serverConfigured = true)
    }

    override fun onNewToken(token: String) {
        // A fresh push address: save it again if order updates are on.
        (applicationContext as WoodimensionApplication).container.syncPush()
    }
}
