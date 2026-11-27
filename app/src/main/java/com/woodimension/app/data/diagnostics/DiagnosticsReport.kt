package com.woodimension.app.data.diagnostics

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import androidx.core.content.pm.PackageInfoCompat
import com.woodimension.app.data.model.UserPreferences
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.random.Random

/** Facts about the phone and the installed app. Nothing here identifies the person. */
data class DeviceSnapshot(
    val appVersionName: String,
    val appVersionCode: Long,
    val buildType: String,
    val manufacturer: String,
    val model: String,
    val androidVersion: String,
    val sdkInt: Int,
    val screenWidthDp: Int,
    val screenHeightDp: Int,
    val density: Float,
    val fontScale: Float,
    val language: String,
    val systemDarkMode: Boolean,
    val materialYouSupported: Boolean,
) {
    companion object {
        fun capture(context: Context): DeviceSnapshot {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            val config = context.resources.configuration
            return DeviceSnapshot(
                appVersionName = info.versionName.orEmpty(),
                appVersionCode = PackageInfoCompat.getLongVersionCode(info),
                buildType = when {
                    context.packageName.endsWith(".debug") -> "debug"
                    context.packageName.endsWith(".demo") -> "demo"
                    else -> "release"
                },
                manufacturer = Build.MANUFACTURER.orEmpty(),
                model = Build.MODEL.orEmpty(),
                androidVersion = Build.VERSION.RELEASE.orEmpty(),
                sdkInt = Build.VERSION.SDK_INT,
                screenWidthDp = config.screenWidthDp,
                screenHeightDp = config.screenHeightDp,
                density = context.resources.displayMetrics.density,
                fontScale = config.fontScale,
                language = Locale.getDefault().language,
                systemDarkMode = (config.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES,
                materialYouSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
            )
        }
    }
}

/** Collection totals only: never names, codes or anything the user typed. */
data class UsageCounts(
    val products: Int,
    val designs: Int,
    val badgesUnlocked: Int,
    val badgesTotal: Int,
)

/**
 * Which parts the user chose to include. The report ID, the time and the note are always there
 * (the note can be left empty). Error logs and crash details are off until the user ticks them.
 */
data class DiagnosticsOptions(
    val appVersion: Boolean = true,
    val androidVersion: Boolean = true,
    val device: Boolean = true,
    val settings: Boolean = true,
    val usage: Boolean = false,
    val errorLogs: Boolean = false,
    val crash: Boolean = false,
)

/**
 * Builds the plain-text diagnostics email. The user sees exactly this text before sending.
 * Deliberately excluded: display name, registration codes, product names, personalisation,
 * design names, text and references, device identifiers (serials, advertising ID, IMEI), and
 * anything else typed in the app (except the optional note, which is also sanitised).
 */
object DiagnosticsReport {

    private const val ID_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789" // no 0/O or 1/I

    /** A random reference like "7F3K-92QD", so replies can mention a specific report. */
    fun newReportId(random: Random = Random.Default): String =
        (1..8).map { ID_ALPHABET[random.nextInt(ID_ALPHABET.length)] }
            .joinToString("")
            .let { "${it.take(4)}-${it.drop(4)}" }

    fun subject(device: DeviceSnapshot, reportId: String, options: DiagnosticsOptions = DiagnosticsOptions()): String =
        if (options.appVersion) {
            "${DiagnosticsConfig.SUBJECT_TAG} ${device.appVersionName} · Report $reportId"
        } else {
            "${DiagnosticsConfig.SUBJECT_TAG} Report $reportId"
        }

    fun body(
        reportId: String,
        createdAt: Instant,
        device: DeviceSnapshot,
        prefs: UserPreferences,
        usage: UsageCounts,
        note: String,
        options: DiagnosticsOptions = DiagnosticsOptions(),
        errors: List<String> = emptyList(),
        crash: String? = null,
    ): String = buildString {
        appendLine(DiagnosticsConfig.BODY_START)
        appendLine("Report ID: $reportId")
        appendLine("Created: ${createdAt.truncatedTo(ChronoUnit.SECONDS)}")
        if (options.appVersion) {
            appendLine()
            appendLine("[App]")
            appendLine("Version: ${device.appVersionName} (${device.appVersionCode})")
            appendLine("Build: ${device.buildType}")
        }
        if (options.androidVersion) {
            appendLine()
            appendLine("[Android]")
            appendLine("Android: ${device.androidVersion} (API ${device.sdkInt})")
            appendLine("Language: ${device.language}")
            appendLine("System dark mode: ${onOff(device.systemDarkMode)}")
            appendLine("Material You supported: ${yesNo(device.materialYouSupported)}")
        }
        if (options.device) {
            appendLine()
            appendLine("[Device]")
            appendLine("Model: ${device.manufacturer} ${device.model}")
            appendLine("Screen: ${device.screenWidthDp} x ${device.screenHeightDp} dp, density ${device.density}")
            appendLine("System font scale: ${device.fontScale}")
        }
        if (options.settings) {
            appendLine()
            appendLine("[App settings]")
            appendLine("Theme: ${prefs.themeMode.label}")
            appendLine("Colour theme: ${prefs.colorTheme.label}")
            appendLine("Pure black (OLED): ${onOff(prefs.oledBlack)}")
            appendLine("Navigation bar: ${prefs.navBarStyle.label}, tab labels ${onOff(prefs.navLabels)}")
            appendLine("Reduce motion: ${onOff(prefs.reducedMotion)}")
            appendLine("Performance mode: ${prefs.performanceMode.label}")
            appendLine("Haptic feedback: ${onOff(prefs.hapticsEnabled)}")
            appendLine("Text size: ${prefs.textScale.label}")
            appendLine("High contrast: ${onOff(prefs.highContrast)}")
        }
        if (options.usage) {
            appendLine()
            appendLine("[Usage, totals only]")
            appendLine("Registered products: ${usage.products}")
            appendLine("Saved designs: ${usage.designs}")
            appendLine("Badges unlocked: ${usage.badgesUnlocked} of ${usage.badgesTotal}")
        }
        if (options.errorLogs) {
            appendLine()
            appendLine("[Recent errors, newest last]")
            if (errors.isEmpty()) appendLine("(none recorded)") else errors.forEach { appendLine(LogSanitizer.clean(it)).appendLine() }
        }
        if (options.crash) {
            appendLine()
            appendLine("[Last crash]")
            appendLine(crash?.let(LogSanitizer::clean) ?: "(none recorded)")
        }
        appendLine()
        appendLine("[Problem description]")
        appendLine(cleanNote(note).ifBlank { "(none)" })
        appendLine()
        appendLine("Not included: name, registration codes, product details, designs, device identifiers or anything else typed in the app.")
        append(DiagnosticsConfig.BODY_END)
    }

    /**
     * Trims the note, removes codes, emails, links, paths and long numbers ([LogSanitizer]),
     * and "defangs" what's left of web links (http:// becomes hxxp://), so a genuine report never
     * contains a clickable link. That lets the developer treat any "diagnostics" email with a
     * live link as junk.
     */
    fun cleanNote(note: String): String =
        LogSanitizer.clean(note.take(DiagnosticsConfig.MAX_NOTE_LENGTH))
            .take(DiagnosticsConfig.MAX_NOTE_LENGTH)
            .trim()
            .replace(Regex("(?i)\\bhttp(s?)://"), "hxxp$1://")
            .replace(Regex("(?i)\\bwww\\."), "www[.]")

    private fun onOff(value: Boolean) = if (value) "on" else "off"
    private fun yesNo(value: Boolean) = if (value) "yes" else "no"
}
