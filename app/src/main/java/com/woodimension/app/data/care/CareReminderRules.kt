package com.woodimension.app.data.care

import com.woodimension.app.data.content.WoodCare

/** When a care reminder is due, kept free of Android so it can be tested. */
object CareReminderRules {
    private const val DAY_MILLIS = 86_400_000L

    /** The moment the next reminder is due: an interval after the last care, or after reminders were switched on. */
    fun dueAt(since: Long, lastDone: Long?, intervalDays: Int): Long = (lastDone ?: since) + intervalDays * DAY_MILLIS

    /**
     * Due once the interval has passed, and only once per due moment: after a reminder was sent
     * there's no repeat until the person marks care as done (which moves the due moment on).
     */
    fun isDue(since: Long, lastDone: Long?, lastNotified: Long?, now: Long, intervalDays: Int): Boolean {
        val due = dueAt(since, lastDone, intervalDays)
        return now >= due && (lastNotified == null || lastNotified < due)
    }

    /** Marking care as done after reminders counts toward Wood Care Expert once enough has been done. */
    fun countsTowardExpert(totalCareDone: Int, needed: Int = WoodCare.CARE_DONE_FOR_EXPERT): Boolean = totalCareDone >= needed
}
