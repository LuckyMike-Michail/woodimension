package com.woodimension.app.data.support

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri

/**
 * Woodimension's general support mailbox, for Help & support › Email us. Like diagnostics and order requests, the
 * app never sends anything itself: it opens the customer's own email app addressed to this mailbox, and they write
 * and press Send there. Nothing is filled in about them or their phone.
 */
object SupportEmail {
    const val ADDRESS: String = "woodimension.support@gmail.com"

    /** Opens the email app on a new message to Woodimension. False if the phone has no email app. */
    fun open(context: Context): Boolean {
        val intent = Intent(Intent.ACTION_SENDTO, ("mailto:" + Uri.encode(ADDRESS) + "?subject=" + Uri.encode("Woodimension help")).toUri())
        return try {
            context.startActivity(Intent.createChooser(intent, "Email Woodimension").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }
}
