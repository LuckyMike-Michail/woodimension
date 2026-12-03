package com.woodimension.app.data.update

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.woodimension.app.WoodimensionApplication
import com.woodimension.app.data.model.NotificationCategory
import com.woodimension.app.data.notifications.Notifier
import com.woodimension.app.data.preferences.UserPreferencesRepository
import com.woodimension.app.ui.navigation.Routes
import kotlinx.coroutines.flow.first
import java.time.Duration
import java.time.Instant
import java.util.concurrent.TimeUnit

/** Settings › Check for updates › Update reminders. Off unless the customer picks a delay. */
enum class UpdateReminder(val label: String, val days: Long?) {
    Off("Off", null),
    OneDay("1 day after a new version is out", 1),
    OneWeek("1 week after a new version is out", 7),
}

object UpdateReminderRules {
    /**
     * Remind about [latestVersion] when it's newer than the installed version, has been out on
     * GitHub for at least the chosen time, and hasn't been reminded about before. A newer version
     * than the one last reminded about starts its own timer.
     */
    fun shouldRemind(
        choice: UpdateReminder,
        installedVersion: String,
        latestVersion: String,
        publishedAt: Instant?,
        alreadyRemindedVersion: String?,
        now: Instant,
    ): Boolean {
        val days = choice.days ?: return false
        if (publishedAt == null) return false
        if (AppVersion.compare(latestVersion, installedVersion) <= 0) return false
        if (alreadyRemindedVersion != null && AppVersion.compare(latestVersion, alreadyRemindedVersion) <= 0) return false
        return !publishedAt.plus(Duration.ofDays(days)).isAfter(now)
    }
}

/**
 * Background update reminders. They only ask GitHub for the latest release (as Check for
 * updates does): nothing about the customer is sent. At most once a day, on a network connection.
 */
class UpdateReminders(
    private val context: Context,
    private val checker: UpdateChecker,
    private val preferences: UserPreferencesRepository,
    private val notifier: Notifier,
    private val installedVersion: String,
    private val isDemo: Boolean,
    private val clock: () -> Instant = Instant::now,
) {
    /** Saves the choice, turns on the App updates notification kind with it, and schedules or stops the daily check. */
    suspend fun choose(choice: UpdateReminder) {
        preferences.setUpdateReminder(choice)
        if (choice != UpdateReminder.Off) preferences.setNotificationCategory(NotificationCategory.Updates, true)
        schedule(choice)
    }

    fun schedule(choice: UpdateReminder) {
        val work = WorkManager.getInstance(context)
        if (choice == UpdateReminder.Off) {
            work.cancelUniqueWork(UNIQUE_NAME)
            return
        }
        work.enqueueUniquePeriodicWork(
            UNIQUE_NAME, ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<UpdateReminderWorker>(1, TimeUnit.DAYS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build(),
        )
    }

    /** One background check. Returns true if a reminder was shown. */
    suspend fun check(): Boolean {
        val prefs = preferences.preferences.first()
        if (prefs.updateReminder == UpdateReminder.Off || !prefs.notifications.isOn(NotificationCategory.Updates)) return false
        val latest = (checker.check(installedVersion, isDemo) as? UpdateCheckResult.Available)?.latest ?: return false
        if (!UpdateReminderRules.shouldRemind(prefs.updateReminder, installedVersion, latest.version, latest.publishedAt, prefs.updateRemindedVersion.ifBlank { null }, clock())) return false
        val shown = remind(latest.version, prefs.notifications, evenInForeground = false)
        if (shown) preferences.setUpdateRemindedVersion(latest.version)
        return shown
    }

    /** Demo builds: show a sample reminder straight away, even with the app open, so it can be tried. */
    suspend fun sampleNow(): Boolean {
        val prefs = preferences.preferences.first()
        return remind("9.9.9 (sample)", prefs.notifications.copy(enabled = prefs.notifications.enabled + NotificationCategory.Updates), evenInForeground = true)
    }

    private fun remind(version: String, notifications: com.woodimension.app.data.model.NotificationPreferences, evenInForeground: Boolean) =
        notifier.show(
            NotificationCategory.Updates, notifications,
            title = "Woodimension $version is available",
            text = "Tap to see what's new since your version.",
            route = Routes.UPDATE_CHANGES,
            notificationId = 7000,
            evenInForeground = evenInForeground,
        )

    companion object {
        const val UNIQUE_NAME = "update_reminders"
    }
}

class UpdateReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val container = (applicationContext as WoodimensionApplication).container
        // A failed check (offline, GitHub busy) just waits for tomorrow's run.
        runCatching { container.updateReminders.check() }
        return Result.success()
    }
}
