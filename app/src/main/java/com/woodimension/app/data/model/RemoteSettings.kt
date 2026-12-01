package com.woodimension.app.data.model

/**
 * What Woodimension's staff have switched on from Studio: remote config switches and the "new version" notice. The app
 * only ever READS these (a plain download that sends nothing about the person), and everything is off when it can't.
 */
data class RemoteSettings(
    val maintenance: Boolean = false,
    val maintenanceText: String = "",
    val noticeOn: Boolean = false,
    val noticeText: String = "",
    /** Versions below this should update; 0 means no minimum. */
    val minVersionCode: Int = 0,
    val latestVersionName: String? = null,
    val latestVersionCode: Int = 0,
    val latestNotes: String = "",
)

/** A card shown at the top of Home because of [RemoteSettings]. */
sealed interface HomeNotice {
    val key: String

    data class Maintenance(val text: String) : HomeNotice { override val key = "maintenance" }
    data class Notice(val text: String) : HomeNotice { override val key = "notice" }
    /** [required] when the installed version is below the minimum staff set. */
    data class UpdateAvailable(val versionName: String, val notes: String, val required: Boolean) : HomeNotice { override val key = "update" }
}

object RemoteSettingsRules {
    /** The cards to show for [settings] on a phone running [installedVersionCode], most important first. */
    fun notices(settings: RemoteSettings, installedVersionCode: Int): List<HomeNotice> = buildList {
        if (settings.maintenance) add(HomeNotice.Maintenance(settings.maintenanceText.ifBlank { "Woodimension's online features are paused for a short while. Everything on your phone still works." }))
        val required = settings.minVersionCode > installedVersionCode
        val newer = settings.latestVersionCode > installedVersionCode && !settings.latestVersionName.isNullOrBlank()
        if (required || newer) {
            add(HomeNotice.UpdateAvailable(settings.latestVersionName ?: "a newer version", settings.latestNotes, required))
        }
        if (settings.noticeOn && settings.noticeText.isNotBlank()) add(HomeNotice.Notice(settings.noticeText))
    }
}
