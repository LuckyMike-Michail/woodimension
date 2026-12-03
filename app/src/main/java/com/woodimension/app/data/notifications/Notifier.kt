package com.woodimension.app.data.notifications

import android.Manifest
import android.app.Activity
import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.woodimension.app.MainActivity
import com.woodimension.app.R
import com.woodimension.app.data.model.NotificationCategory
import com.woodimension.app.data.model.NotificationPreferences
import java.util.concurrent.atomic.AtomicInteger

/**
 * Decides whether a notification may be shown. Pure, so the rules are unit-tested:
 * - the customer switched the category on;
 * - Android allows notifications for the app (the permission was granted);
 * - it's about something that happened on this phone ([NotificationCategory.needsServer]
 *   categories need Woodimension's notification service, which isn't set up, so they never
 *   show yet);
 * - the app isn't already on screen (there it shows its own messages instead).
 */
object NotificationPolicy {
    fun shouldShow(
        category: NotificationCategory,
        preferences: NotificationPreferences,
        permissionGranted: Boolean,
        appInForeground: Boolean,
        serverConfigured: Boolean = false,
    ): Boolean = preferences.isOn(category) &&
        permissionGranted &&
        !appInForeground &&
        (!category.needsServer || serverConfigured)
}

/** Counts started activities, so notifications aren't shown while the app is on screen. */
class ForegroundTracker : Application.ActivityLifecycleCallbacks {
    private val started = AtomicInteger(0)
    val isInForeground: Boolean get() = started.get() > 0

    override fun onActivityStarted(activity: Activity) { started.incrementAndGet() }
    override fun onActivityStopped(activity: Activity) { started.updateAndGet { (it - 1).coerceAtLeast(0) } }
    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
    override fun onActivityResumed(activity: Activity) = Unit
    override fun onActivityPaused(activity: Activity) = Unit
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
    override fun onActivityDestroyed(activity: Activity) = Unit
}

/**
 * Shows optional local notifications. Never promotional. Order categories are marked private:
 * on a locked screen Android shows only "Woodimension · Order update", not the details.
 */
class Notifier(private val context: Context, private val foreground: ForegroundTracker) {

    fun permissionGranted(): Boolean {
        val runtimeOk = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        return runtimeOk && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    /** Posts a notification if [NotificationPolicy] allows it. Returns true if it was shown. */
    /**
     * Shows a notification. [route] (a navigation route such as "owned/3") is opened when it's tapped;
     * [notificationId] lets several notifications of one kind sit side by side (one per piece).
     */
    fun show(
        category: NotificationCategory,
        preferences: NotificationPreferences,
        title: String,
        text: String,
        route: String? = null,
        notificationId: Int = category.ordinal + 1000,
        /** True for a notification that arrived from Woodimension's service (a push message), so server categories may show. */
        serverConfigured: Boolean = false,
        /** Demo samples only: show it even while the app is open, so it can be tried. */
        evenInForeground: Boolean = false,
    ): Boolean {
        val inForeground = foreground.isInForeground && !evenInForeground
        if (!NotificationPolicy.shouldShow(category, preferences, permissionGranted(), inForeground, serverConfigured)) return false
        ensureChannel(category)
        val open = PendingIntent.getActivity(
            context, notificationId,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP).apply {
                if (route != null) putExtra(MainActivity.EXTRA_ROUTE, route)
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val builder = NotificationCompat.Builder(context, channelId(category))
            .setSmallIcon(R.drawable.ic_stat_woodimension)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(open)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setVisibility(if (category.private) NotificationCompat.VISIBILITY_PRIVATE else NotificationCompat.VISIBILITY_PUBLIC)
        if (category.private) {
            builder.setPublicVersion(
                NotificationCompat.Builder(context, channelId(category))
                    .setSmallIcon(R.drawable.ic_stat_woodimension)
                    .setContentTitle("Woodimension")
                    .setContentText("Order update")
                    .build(),
            )
        }
        return try {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
            true
        } catch (e: SecurityException) {
            false
        }
    }

    private fun channelId(category: NotificationCategory) = "woodimension_${category.key}"

    private fun ensureChannel(category: NotificationCategory) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(channelId(category)) != null) return
        manager.createNotificationChannel(
            NotificationChannel(channelId(category), category.label, NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = category.description
                lockscreenVisibility = if (category.private) android.app.Notification.VISIBILITY_PRIVATE else android.app.Notification.VISIBILITY_PUBLIC
            },
        )
    }
}
