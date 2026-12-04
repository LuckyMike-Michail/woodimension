package com.woodimension.shared

/** Names of the Firestore collections (docs/BACKEND_ARCHITECTURE.md describes each). */
object Collections {
    const val USERS = "users"
    const val PRODUCTS = "products"
    const val PRODUCT_CATEGORIES = "productCategories"
    const val ORDERS = "orders"
    const val ORDER_EVENTS = "orderEvents"
    const val ORDER_NOTES = "orderNotes"
    const val COLLECTIONS = "collections"
    const val REDEMPTION_CODES = "redemptionCodes"
    const val ACHIEVEMENTS = "achievements"
    const val ANNOUNCEMENTS = "announcements"
    const val DIAGNOSTICS = "diagnostics"
    const val FEEDBACK = "feedback"
    const val SUPPORT_TICKETS = "supportTickets"
    const val POLLS = "polls"
    const val POLL_VOTES = "pollVotes"
    const val FEATURE_FLAGS = "featureFlags"
    const val APP_RELEASES = "appReleases"
    const val ADMIN_AUDIT_LOGS = "adminAuditLogs"
    const val POLL_TALLIES = "pollTallies"
    const val PUSH_TOKENS = "pushTokens"
    const val LABS_PROJECTS = "labsProjects"
    const val ADMIN_STATS = "adminStats"
}

/** Cloud Functions the apps call (region [FUNCTIONS_REGION]). */
object CloudFunctions {
    const val FUNCTIONS_REGION = "europe-west1"
    const val ADMIN_SET_ORDER_STATUS = "adminSetOrderStatus"
    const val CUSTOMER_CANCEL_ORDER = "customerCancelOrder"
    const val SUBMIT_ORDER = "submitOrder"
    const val ADMIN_CREATE_CODES = "adminCreateCodes"
    const val REDEEM_CODE = "redeemCode"
    /** Giving a registered piece to someone (backend/functions/src/gifts.ts). */
    const val OFFER_GIFT = "offerGift"
    const val GIFT_STATUS = "giftStatus"
    const val CANCEL_GIFT = "cancelGift"
    const val RECEIVE_GIFT = "receiveGift"
    const val ADMIN_PUBLISH_POLL_RESULTS = "adminPublishPollResults"
    const val SEND_SUPPORT_MESSAGE = "sendSupportMessage"
    const val DELETE_SUPPORT_TICKET = "deleteSupportTicket"
    const val ADMIN_REFRESH_STATS = "adminRefreshStats"
    const val ADMIN_LIST_STAFF = "adminListStaff"
    /** Staff confirm a pickup after scanning the customer's code (backend/functions/src/handover.ts). */
    const val ADMIN_CONFIRM_HANDOVER = "adminConfirmHandover"
}

/** Feature flags (`featureFlags/<id>`). Every flag has a safe default for when the backend can't be reached. */
enum class FeatureFlag(val id: String, val defaultEnabled: Boolean) {
    /** SMS phone verification. Off until billing and privacy arrangements are approved. */
    PhoneAuth("phoneAuth", false),
    MaintenanceMode("maintenanceMode", false),
}

/** Which backend an app build talks to. */
enum class CloudEnvironment {
    /** Demo build: sample data on the phone only. No cloud classes are even included. */
    Demo,

    /** Debug build or tests: a local Firebase Emulator Suite on the developer's PC. */
    Emulator,

    /** A real Firebase project. None exists yet; this stays unused until the owner approves one. */
    Production,
}

/**
 * Where an app build's backend is. Contains no secrets: a Firebase web API key identifies the
 * project, it doesn't authorise anything (the rules and App Check do). For [CloudEnvironment.Emulator]
 * the project id is a `demo-` one, which can never reach a real project.
 */
data class CloudConfig(
    val environment: CloudEnvironment,
    val projectId: String,
    val applicationId: String,
    val apiKey: String,
    /** Host the emulators run on, as seen from the device (the Android emulator's alias for the PC is 10.0.2.2). */
    val emulatorHost: String = EMULATOR_HOST_FROM_ANDROID_EMULATOR,
) {
    val isConfigured: Boolean get() = when (environment) {
        CloudEnvironment.Demo -> false
        CloudEnvironment.Emulator -> projectId.startsWith("demo-")
        CloudEnvironment.Production -> projectId.isNotBlank() && !projectId.startsWith("demo-") && apiKey.isNotBlank() && applicationId.isNotBlank()
    }

    companion object {
        const val EMULATOR_HOST_FROM_ANDROID_EMULATOR = "10.0.2.2"
        const val EMULATOR_PROJECT_ID = "demo-woodimension"
        const val AUTH_PORT = 9099
        const val FIRESTORE_PORT = 8080
        const val FUNCTIONS_PORT = 5001
        const val STORAGE_PORT = 9199

        /** A well-formed but meaningless Firebase app id: the Functions client insists on the format `1:<number>:android:<hex>`. */
        /** Firebase insists a key is exactly 39 characters starting with "A". This is a placeholder shaped like one; it is not a real key and works nowhere. */
        const val EMULATOR_API_KEY = "AIzaSyEmulatorPlaceholderNotARealKey000"
        const val EMULATOR_APP_ID = "1:000000000000:android:0000000000000000"

        fun emulator(applicationId: String = EMULATOR_APP_ID, host: String = EMULATOR_HOST_FROM_ANDROID_EMULATOR) = CloudConfig(
            environment = CloudEnvironment.Emulator,
            projectId = EMULATOR_PROJECT_ID,
            applicationId = applicationId,
            apiKey = EMULATOR_API_KEY,
            emulatorHost = host,
        )

        /** Used by release builds until a real Firebase project exists. */
        val NotSetUp = CloudConfig(CloudEnvironment.Production, projectId = "", applicationId = "", apiKey = "")
    }
}
