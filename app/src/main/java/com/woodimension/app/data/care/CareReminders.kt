package com.woodimension.app.data.care

import com.woodimension.app.data.content.WoodCare
import com.woodimension.app.data.local.RegisteredProductDao
import com.woodimension.app.data.model.NotificationCategory
import com.woodimension.app.data.notifications.Notifier
import com.woodimension.app.data.preferences.UserPreferencesRepository
import com.woodimension.app.data.repository.toDomain
import com.woodimension.app.ui.navigation.Routes
import kotlinx.coroutines.flow.first

/**
 * Sends the care reminders that are due, on the phone, with no server. Run once a day by
 * [CareReminderWorker]. A reminder isn't marked as sent unless it was actually shown, so one that
 * was held back (for example while the app is open) is tried again next time.
 */
class CareReminders(
    private val dao: RegisteredProductDao,
    private val preferences: UserPreferencesRepository,
    private val notifier: Notifier,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    suspend fun checkDue(): Int {
        val notifications = preferences.preferences.first().notifications
        if (!notifications.isOn(NotificationCategory.CareReminders)) return 0
        val now = clock()
        var sent = 0
        dao.withCareReminders().forEach { entity ->
            val product = entity.toDomain()
            val since = product.careReminderSince?.toEpochMilli() ?: return@forEach
            val plan = WoodCare.planFor(product.category, product.woodType)
            if (!CareReminderRules.isDue(since, product.careLastDone?.toEpochMilli(), product.careLastNotified?.toEpochMilli(), now, plan.intervalDays)) return@forEach
            val shown = notifier.show(
                NotificationCategory.CareReminders, notifications,
                title = plan.nextTask(product.careDoneCount),
                text = "${product.productName}: open its passport to see the care guide and mark it done.",
                route = Routes.owned(product.id),
                notificationId = 5000 + product.id.toInt(),
            )
            if (shown) { dao.markCareNotified(product.id, now); sent++ }
        }
        return sent
    }
}
