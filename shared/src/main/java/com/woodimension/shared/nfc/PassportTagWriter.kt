package com.woodimension.shared.nfc

import android.app.Activity
import android.content.Context
import android.nfc.FormatException
import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.tech.Ndef
import android.nfc.tech.NdefFormatable
import com.woodimension.shared.PassportTag
import java.io.IOException

/**
 * Writes a passport link to an NFC tag (used by Woodimension and Woodimension Studio). The only
 * Android code in the shared module, so both apps write tags exactly the same way.
 */
object PassportTagWriter {
    enum class NfcState { Missing, Off, Ready }

    fun state(context: Context): NfcState {
        val adapter = NfcAdapter.getDefaultAdapter(context) ?: return NfcState.Missing
        return if (adapter.isEnabled) NfcState.Ready else NfcState.Off
    }

    sealed interface Result {
        data object Written : Result
        data class Failed(val message: String) : Result
    }

    fun message(serial: String): NdefMessage = NdefMessage(arrayOf(NdefRecord.createUri(PassportTag.uri(serial))))

    /**
     * Listens for a tag while [activity] is showing, writes [serial] to the first one held to
     * the phone, and stops. Normal tag handling (opening passports) is paused meanwhile.
     */
    fun start(activity: Activity, serial: String, lock: Boolean, onResult: (Result) -> Unit) {
        val adapter = NfcAdapter.getDefaultAdapter(activity) ?: return onResult(Result.Failed("This phone has no NFC."))
        val flags = NfcAdapter.FLAG_READER_NFC_A or NfcAdapter.FLAG_READER_NFC_B or NfcAdapter.FLAG_READER_NFC_F or
            NfcAdapter.FLAG_READER_NFC_V or NfcAdapter.FLAG_READER_NO_PLATFORM_SOUNDS
        adapter.enableReaderMode(activity, { tag ->
            val result = write(tag, serial, lock)
            activity.runOnUiThread {
                runCatching { adapter.disableReaderMode(activity) }
                onResult(result)
            }
        }, flags, null)
    }

    fun stop(activity: Activity) {
        runCatching { NfcAdapter.getDefaultAdapter(activity)?.disableReaderMode(activity) }
    }

    /** Runs off the main thread (NFC's own thread). */
    fun write(tag: Tag, serial: String, lock: Boolean): Result {
        val message = message(serial)
        try {
            val ndef = Ndef.get(tag)
            if (ndef != null) {
                ndef.connect()
                try {
                    if (!ndef.isWritable) return Result.Failed("This tag is locked, so it can't be written. Use a new tag.")
                    if (ndef.maxSize < message.toByteArray().size) return Result.Failed("This tag is too small. Use an NTAG213 or bigger.")
                    ndef.writeNdefMessage(message)
                    if (lock && !ndef.makeReadOnly()) return Result.Failed("Written, but the tag couldn't be locked.")
                } finally {
                    runCatching { ndef.close() }
                }
                return Result.Written
            }
            val formatable = NdefFormatable.get(tag)
            if (formatable != null) {
                formatable.connect()
                try {
                    if (lock) formatable.formatReadOnly(message) else formatable.format(message)
                } finally {
                    runCatching { formatable.close() }
                }
                return Result.Written
            }
            // Bank cards, watches paying by phone, travel cards and so on.
            return Result.Failed("That isn't a writable tag (a bank card or watch, for example). Use a blank NFC sticker such as an NTAG213.")
        } catch (e: IOException) {
            return Result.Failed("The tag moved away before it was written. Hold it still against the phone and try again.")
        } catch (e: FormatException) {
            return Result.Failed("The tag couldn't be prepared. Try another tag.")
        } catch (e: Exception) {
            return Result.Failed("Couldn't write the tag: ${e.message ?: "unknown problem"}.")
        }
    }
}
