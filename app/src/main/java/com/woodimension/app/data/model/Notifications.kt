package com.woodimension.app.data.model

/**
 * Notification categories the customer can switch on or off one by one.
 *
 * [needsServer] categories arrive as push messages from Woodimension's notification service (release builds with a
 * configured project). Demo builds have no service, so these can be chosen but nothing is ever sent. [private] categories
 * carry order details, so they are hidden on the lock screen.
 */
enum class NotificationCategory(
    val key: String,
    val label: String,
    val description: String,
    val defaultOn: Boolean,
    val needsServer: Boolean,
    val private: Boolean,
) {
    DesignApproval("design_approval", "Design approved", "When Woodimension approves a design you sent.", true, needsServer = true, private = true),
    ChangesRequested("changes_requested", "Changes requested", "When Woodimension asks for a change to your design.", true, needsServer = true, private = true),
    Manufacturing("manufacturing", "Manufacturing progress", "When your order moves to a new production stage.", true, needsServer = true, private = true),
    ReadyForCollection("ready_for_collection", "Ready for collection", "When your order can be collected.", true, needsServer = true, private = true),
    Registration("registration", "Product registered", "When a product joins your collection.", true, needsServer = false, private = false),
    Achievements("achievements", "Badges unlocked", "When you unlock an achievement.", true, needsServer = false, private = false),
    Polls("polls", "New community polls", "When a new poll opens in Woodimension Labs.", false, needsServer = true, private = false),
    Updates("updates", "App updates", "A reminder when a new version has been out for a while. Choose when in Check for updates › Update reminders.", false, needsServer = false, private = false),
    CareReminders("care_reminders", "Care reminders", "When a piece you switched reminders on for is due some care. Scheduled on this phone.", true, needsServer = false, private = false),
    News("news", "News from Woodimension", "When Woodimension posts news, like a new product or a workshop.", false, needsServer = true, private = false),
    Support("support", "Replies to your messages", "When Woodimension replies to a message you sent from Help & support.", true, needsServer = true, private = true);

    companion object {
        fun fromKey(key: String): NotificationCategory? = entries.firstOrNull { it.key == key }
    }
}

/** The customer's choices. Categories not mentioned use their default. */
data class NotificationPreferences(
    val enabled: Set<NotificationCategory> = NotificationCategory.entries.filter { it.defaultOn }.toSet(),
    /** The Android permission prompt was shown once; never show it again automatically. */
    val permissionAsked: Boolean = false,
) {
    fun isOn(category: NotificationCategory) = category in enabled
}
