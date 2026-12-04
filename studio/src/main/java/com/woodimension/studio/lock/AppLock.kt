package com.woodimension.studio.lock

import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Optional fingerprint lock for Studio (Settings > App lock). When it's on, Studio asks for a fingerprint every time it
 * opens and every time you come back to it, after the staff sign-in has already succeeded. It uses Android's own
 * fingerprint prompt: the fingerprint never leaves the phone and Studio never sees it, only "it matched".
 *
 * Only strong biometrics count (no face unlock that a photo could fool, no PIN fallback). If the fingerprint can't be
 * used, "Sign out" on the lock screen is the way back in: it turns the lock off, and the Google staff sign-in is needed
 * again, which is itself a strong check.
 */
class AppLock(context: Context) {
    private val prefs = context.getSharedPreferences("studio_lock", Context.MODE_PRIVATE)

    /** The setting. Changed only after a successful fingerprint (see [AppLockPrompt]). */
    var enabled by mutableStateOf(prefs.getBoolean("enabled", false))
        private set

    /** True while Studio is waiting for the fingerprint. Starts locked when the lock is on (every app start). */
    var locked by mutableStateOf(enabled)
        private set

    fun turn(on: Boolean) {
        enabled = on
        prefs.edit().putBoolean("enabled", on).apply()
        if (!on) locked = false
    }

    /** Until when Studio's own pickup-code scanner (a Google Play services screen on top of Studio) may be open. */
    private var scannerUntil = 0L

    /**
     * Studio is opening Google's code scanner, which covers Studio like another app would. Leaving for it doesn't lock
     * Studio, for at most [SCANNER_GRACE_MILLIS]; [scannerClosed] ends that as soon as the scan is over.
     */
    fun scannerOpening(now: Long = android.os.SystemClock.elapsedRealtime()) { scannerUntil = now + SCANNER_GRACE_MILLIS }
    fun scannerClosed() { scannerUntil = 0L }

    /** Studio went to the background (not a rotation): lock it for when it comes back, unless it's our own scanner. */
    fun onLeftApp(now: Long = android.os.SystemClock.elapsedRealtime()) {
        if (enabled && now >= scannerUntil) locked = true
    }
    fun unlocked() { locked = false }

    enum class Availability { Ready, NoFingerprint, NotSupported }

    companion object {
        const val SCANNER_GRACE_MILLIS = 2 * 60 * 1000L

        /** Whether this phone can do a strong fingerprint check right now. */
        fun availability(context: Context): Availability {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P || !context.packageManager.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT)) {
                return Availability.NotSupported
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val manager = context.getSystemService(BiometricManager::class.java) ?: return Availability.NotSupported
                return when (manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)) {
                    BiometricManager.BIOMETRIC_SUCCESS -> Availability.Ready
                    BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> Availability.NoFingerprint
                    else -> Availability.NotSupported
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val manager = context.getSystemService(BiometricManager::class.java) ?: return Availability.NotSupported
                @Suppress("DEPRECATION")
                return when (manager.canAuthenticate()) {
                    BiometricManager.BIOMETRIC_SUCCESS -> Availability.Ready
                    BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> Availability.NoFingerprint
                    else -> Availability.NotSupported
                }
            }
            return Availability.Ready // Android 9: the prompt itself reports a missing fingerprint
        }
    }
}

/** Shows Android's fingerprint prompt. [onResult] gets null on success, or words to show when it didn't work. */
object AppLockPrompt {
    fun show(activity: Activity, title: String, subtitle: String, onResult: (String?) -> Unit) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) { onResult("This phone's Android version can't use a fingerprint lock."); return }
        val executor = activity.mainExecutor
        val builder = BiometricPrompt.Builder(activity)
            .setTitle(title)
            .setSubtitle(subtitle)
            .setNegativeButton("Cancel", executor) { _, _ -> onResult("Cancelled.") }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) builder.setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) builder.setConfirmationRequired(false)
        builder.build().authenticate(CancellationSignal(), executor, object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = onResult(null)
            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                onResult(if (errorCode == BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED || errorCode == BiometricPrompt.BIOMETRIC_ERROR_CANCELED) "Cancelled." else errString.toString())
            }
            // A finger that didn't match: the prompt stays open and says so itself.
        })
    }
}
