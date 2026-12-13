package com.woodimension.wear

import android.content.Context
import androidx.core.util.AtomicFile
import com.woodimension.shared.watch.PairAnswer
import com.woodimension.shared.watch.PairingRules
import com.woodimension.shared.watch.WatchSnapshot
import com.woodimension.shared.watch.WatchSnapshotCodec
import com.woodimension.shared.watch.WatchPiece
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.security.SecureRandom

/** What the watch knows: which phone it's paired with, the code it's showing, and the phone's last copy. */
data class WatchState(
    /** The paired phone's Wear OS node id; null = not paired. */
    val pairedPhone: String? = null,
    val phoneName: String = "",
    /** The pairing code on screen (only while not paired). */
    val code: String? = null,
    val codeShownAt: Long = 0,
    val snapshot: WatchSnapshot? = null,
    /** When the last copy arrived. */
    val receivedAt: Long = 0,
    /** The phone sent a copy in a newer format than this watch app reads: it needs updating. */
    val phoneNewer: Boolean = false,
) {
    val paired: Boolean get() = pairedPhone != null
}

/**
 * The watch's only storage: a small preferences file (pairing) and the phone's last copy (a JSON file).
 * Everything is wiped when the watch forgets the phone, or the phone unpairs it.
 */
class WatchStore private constructor(context: Context) {
    private val prefs = context.getSharedPreferences("watch_link", Context.MODE_PRIVATE)
    private val copyFile = AtomicFile(File(context.filesDir, "phone_copy.json"))
    private val random = SecureRandom()
    private val _state = MutableStateFlow(load())

    /** Orders whose "ready to collect" card has been seen (by reference), so it only celebrates once. */
    private val _readySeen = MutableStateFlow(prefs.getStringSet(KEY_READY_SEEN, emptySet()).orEmpty())
    val readySeen: StateFlow<Set<String>> = _readySeen.asStateFlow()

    fun markReadySeen(reference: String) {
        // Only the last few are kept: references of orders long gone don't need remembering.
        val next = (_readySeen.value + reference).toList().takeLast(30).toSet()
        _readySeen.value = next
        prefs.edit().putStringSet(KEY_READY_SEEN, next).apply()
    }
    val state: StateFlow<WatchState> = _state.asStateFlow()

    private var wrongTries: Int
        get() = prefs.getInt(KEY_WRONG, 0)
        set(value) { prefs.edit().putInt(KEY_WRONG, value).apply() }

    /** Makes sure an unexpired code is on show while not paired. Returns it (null when paired). */
    @Synchronized
    fun ensureCode(now: Long = System.currentTimeMillis()): String? {
        val s = _state.value
        if (s.paired) return null
        val fresh = s.code != null && now >= s.codeShownAt && now - s.codeShownAt < PairingRules.CODE_LIFETIME_MILLIS
        return if (fresh) s.code else newCode(now)
    }

    /** The phone [from] typed [entered]. Pairs on the right code. */
    @Synchronized
    fun tryPair(entered: String, from: String, now: Long = System.currentTimeMillis()): PairAnswer {
        val s = _state.value
        val decision = PairingRules.check(entered, s.code, s.codeShownAt, wrongTries, s.pairedPhone, from, now)
        wrongTries = decision.wrongTries
        when (decision.answer) {
            PairAnswer.Ok -> {
                prefs.edit().putString(KEY_PHONE, from).remove(KEY_CODE).remove(KEY_CODE_AT).putInt(KEY_WRONG, 0).apply()
                _state.value = s.copy(pairedPhone = from, code = null, codeShownAt = 0)
            }
            PairAnswer.NewCode -> if (!s.paired) newCode(now)
            PairAnswer.Wrong, PairAnswer.Taken -> Unit
        }
        return decision.answer
    }

    @Synchronized
    fun setPhoneName(name: String) {
        if (name.isBlank() || name == _state.value.phoneName) return
        prefs.edit().putString(KEY_PHONE_NAME, name).apply()
        _state.value = _state.value.copy(phoneName = name)
    }

    /** Saves a copy from [from]; ignored unless it's the paired phone. */
    @Synchronized
    fun receive(from: String, bytes: ByteArray, now: Long = System.currentTimeMillis()): Boolean {
        if (from != _state.value.pairedPhone) return false
        val snapshot = WatchSnapshotCodec.decode(bytes)
        if (snapshot == null) {
            // A newer phone app: keep showing the last copy, and say the watch app needs updating.
            if (WatchSnapshotCodec.isNewer(bytes)) _state.value = _state.value.copy(phoneNewer = true)
            return false
        }
        val out = copyFile.startWrite()
        try {
            out.write(bytes)
            copyFile.finishWrite(out)
        } catch (e: Exception) {
            copyFile.failWrite(out)
            return false
        }
        prefs.edit().putLong(KEY_RECEIVED, now).apply()
        _state.value = _state.value.copy(snapshot = snapshot, receivedAt = now, phoneNewer = false)
        return true
    }

    /** Forgets the phone and wipes its copy; a new pairing code goes on show. */
    @Synchronized
    fun forget(now: Long = System.currentTimeMillis()) {
        copyFile.delete()
        prefs.edit().clear().apply()
        _readySeen.value = emptySet()
        _state.value = WatchState()
        newCode(now)
    }

    private fun newCode(now: Long): String {
        val code = PairingRules.newCode(random)
        prefs.edit().putString(KEY_CODE, code).putLong(KEY_CODE_AT, now).putInt(KEY_WRONG, 0).apply()
        _state.value = _state.value.copy(code = code, codeShownAt = now)
        return code
    }

    private fun load(): WatchState {
        val phone = prefs.getString(KEY_PHONE, null)
        val snapshot = if (phone == null) null else runCatching { WatchSnapshotCodec.decode(copyFile.readFully()) }.getOrNull()
        return WatchState(
            pairedPhone = phone,
            phoneName = prefs.getString(KEY_PHONE_NAME, "").orEmpty(),
            code = prefs.getString(KEY_CODE, null),
            codeShownAt = prefs.getLong(KEY_CODE_AT, 0),
            snapshot = snapshot,
            receivedAt = if (snapshot == null) 0 else prefs.getLong(KEY_RECEIVED, 0),
        )
    }

    companion object {
        private const val KEY_PHONE = "phone"
        private const val KEY_PHONE_NAME = "phone_name"
        private const val KEY_CODE = "code"
        private const val KEY_CODE_AT = "code_at"
        private const val KEY_WRONG = "wrong_tries"
        private const val KEY_RECEIVED = "received_at"
        private const val KEY_READY_SEEN = "ready_seen"

        @Volatile private var instance: WatchStore? = null
        fun get(context: Context): WatchStore = instance ?: synchronized(this) {
            instance ?: WatchStore(context.applicationContext).also { instance = it }
        }
    }
}

/**
 * Stable keys for opening one item from a list. A new copy from the phone can reorder or shorten the lists, so a
 * screen that's open must not point at "the third order" but at that order itself.
 */
val com.woodimension.shared.watch.WatchOrder.key: String get() = reference
val WatchPiece.key: String get() = serial.ifBlank { "$name|$registeredAt" }
val com.woodimension.shared.watch.WatchDesign.key: String get() = "$category|$name"

/** A route to one item, e.g. route("order", key): the key is encoded, since names can hold "/" or spaces. */
fun route(base: String, key: String): String = "$base/${android.net.Uri.encode(key)}"
