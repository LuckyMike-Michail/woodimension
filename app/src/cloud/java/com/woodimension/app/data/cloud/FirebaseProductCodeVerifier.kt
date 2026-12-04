package com.woodimension.app.data.cloud

import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.functions.FirebaseFunctionsException
import com.woodimension.app.data.model.VerificationSource
import com.woodimension.app.data.repository.CodeVerification
import com.woodimension.app.data.repository.ProductCodeVerifier
import com.woodimension.shared.CloudFunctions
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout

/**
 * Checks a certificate code with Woodimension's server, which also claims it for this customer in the same step, so a
 * code only ever belongs to one person. The code is sent to the server once, over HTTPS, and is never part of an export,
 * share, QR code or notification. Too many wrong guesses are refused by the server.
 */
class FirebaseProductCodeVerifier(private val identity: FirebaseGuestIdentity) : ProductCodeVerifier {
    override suspend fun verify(code: String): CodeVerification = try {
        if (identity.ensureGuest() !is GuestState.Guest) {
            CodeVerification.Unavailable("Couldn't sign in to Woodimension's service. Check your connection and try again.")
        } else {
            val result = withTimeout(CALL_TIMEOUT_MILLIS) {
                FirebaseFunctions.getInstance(identity.app, CloudFunctions.FUNCTIONS_REGION)
                    .getHttpsCallable(CloudFunctions.REDEEM_CODE).call(mapOf("code" to code)).awaitTask()
            }
            @Suppress("UNCHECKED_CAST")
            val data = result.data as? Map<String, Any?> ?: emptyMap()
            when (data["status"]) {
                "valid" -> CloudCommunityMapper.certificate(code, data)?.let { CodeVerification.Valid(it, VerificationSource.Server) }
                    ?: CodeVerification.Unavailable("Woodimension sent a product the app doesn't know yet. Update the app and try again.")
                "claimed_elsewhere" -> CodeVerification.ClaimedElsewhere
                else -> CodeVerification.Unknown
            }
        }
    } catch (e: TimeoutCancellationException) {
        CodeVerification.Unavailable("Couldn't reach Woodimension. Check your connection and try again.")
    } catch (e: FirebaseFunctionsException) {
        CodeVerification.Unavailable(
            when (e.code) {
                FirebaseFunctionsException.Code.RESOURCE_EXHAUSTED -> "Too many attempts. Please try again in an hour."
                else -> "Couldn't reach Woodimension. Check your connection and try again."
            },
        )
    }
}

/** Woodimension's service can take a while to wake up after a quiet spell (or a new deploy), so allow it time. */
internal const val CALL_TIMEOUT_MILLIS = 45_000L
