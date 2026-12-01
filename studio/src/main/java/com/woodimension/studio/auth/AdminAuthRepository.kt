package com.woodimension.studio.auth

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.GoogleAuthProvider
import com.woodimension.shared.CloudConfig
import com.woodimension.shared.CloudEnvironment
import com.woodimension.shared.StaffAccess
import com.woodimension.studio.cloud.StudioCloud
import com.woodimension.studio.cloud.await
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface AuthState {
    /** This build has no backend (a release build before a Firebase project exists). */
    data object NotConfigured : AuthState
    data object SignedOut : AuthState
    data object Working : AuthState

    /** Signed in with the staff claim. */
    data class Staff(val email: String?) : AuthState

    /** Signed in, but the account has no staff claim: nothing is shown and they are signed out. */
    data class NotStaff(val email: String?) : AuthState
    data class Failed(val message: String) : AuthState
}

/** Which sign-in methods a build offers. Pure, so it can be tested. */
object SignInPolicy {
    /**
     * Email and password exist ONLY for the local emulator, so development can run without a
     * Firebase project. A live backend never offers it: staff sign in with their Google account.
     */
    fun passwordAllowed(config: CloudConfig): Boolean = config.environment == CloudEnvironment.Emulator && config.isConfigured

    fun googleAllowed(config: CloudConfig, webClientId: String): Boolean = config.isConfigured && webClientId.isNotBlank()
}

/**
 * Staff sign-in. Studio never creates accounts (public registration is off: there is no
 * "create account" anywhere), and never grants a role. After sign-in it only reads the account's
 * token to decide what to *show*; the staff claim is set by the server alone, and every action is
 * checked again by the Firestore rules and Cloud Functions.
 */
class AdminAuthRepository(
    private val cloud: StudioCloud,
    private val googleWebClientId: String,
) {
    private val _state = MutableStateFlow<AuthState>(if (cloud.isAvailable) AuthState.SignedOut else AuthState.NotConfigured)
    val state: StateFlow<AuthState> = _state.asStateFlow()

    val passwordAllowed: Boolean get() = SignInPolicy.passwordAllowed(cloud.config)
    val googleAllowed: Boolean get() = SignInPolicy.googleAllowed(cloud.config, googleWebClientId)

    /** Re-checks a session that survived a restart. */
    suspend fun resume() {
        if (!cloud.isAvailable || cloud.auth.currentUser == null) return
        _state.value = AuthState.Working
        _state.value = try {
            decide()
        } catch (e: Exception) {
            // The saved session is no longer valid (revoked, account disabled, backend reset) or the
            // check couldn't be made. Fail safe: forget it and ask for a fresh sign-in; never crash
            // and never stay signed in on a session that couldn't be verified.
            cloud.auth.signOut()
            AuthState.Failed("Your session has ended. Please sign in again.")
        }
    }

    suspend fun signInWithPassword(email: String, password: String) {
        if (!passwordAllowed) {
            _state.value = AuthState.Failed("Email sign-in isn't available in this build.")
            return
        }
        attempt { cloud.auth.signInWithEmailAndPassword(email.trim(), password).await() }
    }

    suspend fun signInWithGoogle(activityContext: Context) {
        if (!googleAllowed) {
            _state.value = AuthState.Failed("Google sign-in isn't set up in this build.")
            return
        }
        attempt {
            val option = GetGoogleIdOption.Builder()
                .setServerClientId(googleWebClientId)
                .setFilterByAuthorizedAccounts(false)
                .build()
            val result = CredentialManager.create(activityContext).getCredential(
                activityContext,
                GetCredentialRequest.Builder().addCredentialOption(option).build(),
            )
            val google = GoogleIdTokenCredential.createFrom(result.credential.data)
            cloud.auth.signInWithCredential(GoogleAuthProvider.getCredential(google.idToken, null)).await()
        }
    }

    fun signOut() {
        if (cloud.isAvailable) cloud.auth.signOut()
        _state.value = if (cloud.isAvailable) AuthState.SignedOut else AuthState.NotConfigured
    }

    private suspend fun attempt(signIn: suspend () -> Unit) {
        _state.value = AuthState.Working
        _state.value = try {
            signIn()
            decide()
        } catch (e: FirebaseAuthException) {
            AuthState.Failed("Couldn't sign in. Check the details and try again.")
        } catch (e: Exception) {
            AuthState.Failed(e.message?.take(160) ?: "Couldn't sign in.")
        }
    }

    /** Staff only if the account's token carries the server-set claim; anyone else is signed straight out. */
    private suspend fun decide(): AuthState {
        val user = cloud.auth.currentUser ?: return AuthState.SignedOut
        val claims = user.getIdToken(true).await().claims
        return if (StaffAccess.isStaff(claims)) {
            AuthState.Staff(user.email)
        } else {
            val email = user.email
            cloud.auth.signOut()
            AuthState.NotStaff(email)
        }
    }
}
