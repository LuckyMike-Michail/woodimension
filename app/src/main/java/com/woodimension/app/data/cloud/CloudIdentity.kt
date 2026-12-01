package com.woodimension.app.data.cloud

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Who this phone is to Woodimension's online backend: a private, anonymous "guest" identity.
 * No name, email, password or phone number is needed. Phone verification, to restore a
 * collection on a new phone, is a later opt-in step and stays off behind a flag until billing and
 * privacy arrangements are approved (see docs/BACKEND_ARCHITECTURE.md).
 *
 * Only debug builds have a real backend (the local emulators). Release and demo builds use
 * [NotConnectedIdentity], which never contacts anything.
 */
interface CloudIdentity {
    /** False when this build has no online backend. */
    val isAvailable: Boolean

    val state: StateFlow<GuestState>

    /** Signs in as a guest if not already (keeps the same identity across restarts), and says who we are. */
    suspend fun ensureGuest(): GuestState

    /** Forgets this phone's online identity. The account's server-side data is deleted separately. */
    fun signOut()
}

sealed interface GuestState {
    /** No backend in this build. */
    data object NotConnected : GuestState

    data object SignedOut : GuestState

    /** [uid] is private: never show it or put it in a diagnostics report. */
    data class Guest(val uid: String) : GuestState

    data class Failed(val message: String) : GuestState
}

/** Never contacts anything: used when a build has no online backend (demo builds, or release without a configured project). */
object NotConnectedIdentity : CloudIdentity {
    override val isAvailable: Boolean = false
    override val state: StateFlow<GuestState> = MutableStateFlow(GuestState.NotConnected)
    override suspend fun ensureGuest(): GuestState = GuestState.NotConnected
    override fun signOut() = Unit
}
