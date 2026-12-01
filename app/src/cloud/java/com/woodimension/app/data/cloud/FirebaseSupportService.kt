package com.woodimension.app.data.cloud

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.functions.FirebaseFunctionsException
import com.woodimension.app.data.model.SupportMessage
import com.woodimension.app.data.model.SupportTicket
import com.woodimension.app.data.remote.RemoteResult
import com.woodimension.app.data.remote.ServiceAvailability
import com.woodimension.app.data.remote.SupportService
import com.woodimension.shared.CloudFunctions
import com.woodimension.shared.Collections
import com.woodimension.shared.SupportKind
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import java.time.Instant

/**
 * Support messages. The customer's text goes to a Woodimension function that checks it and stores only that text, the
 * subject, and the time, under the anonymous account. Nothing about the phone is sent. Looking at the conversations never
 * signs in: an account is only created the first time the customer sends something.
 */
class FirebaseSupportService(private val identity: FirebaseGuestIdentity) : SupportService {
    override val availability: ServiceAvailability = ServiceAvailability.Available

    override suspend fun tickets(): RemoteResult<List<SupportTicket>> = guarded {
        val uid = identity.auth.currentUser?.uid ?: return@guarded RemoteResult.Success(emptyList())
        val docs = identity.firestore.collection(Collections.SUPPORT_TICKETS)
            .whereEqualTo("ownerUid", uid).orderBy("updatedAt", Query.Direction.DESCENDING).get(Source.SERVER).awaitTask()
        RemoteResult.Success(
            docs.documents.map { d ->
                SupportTicket(
                    id = d.id, kind = SupportKind.fromId(d.getString("kind")), subject = d.getString("subject").orEmpty(),
                    open = d.getString("status") != "closed", updatedAt = instant(d.get("updatedAt")),
                )
            },
        )
    }

    override suspend fun messages(ticketId: String): RemoteResult<List<SupportMessage>> = guarded {
        if (identity.auth.currentUser == null) return@guarded RemoteResult.Success(emptyList())
        val docs = identity.firestore.collection(Collections.SUPPORT_TICKETS).document(ticketId).collection("messages")
            .orderBy("at").get(Source.SERVER).awaitTask()
        RemoteResult.Success(docs.documents.map { d -> SupportMessage(d.id, d.getString("author") == "staff", d.getString("text").orEmpty(), instant(d.get("at"))) })
    }

    override suspend fun send(ticketId: String?, kind: SupportKind, subject: String, text: String): RemoteResult<String> = guarded {
        if (identity.ensureGuest() !is GuestState.Guest) return@guarded RemoteResult.Forbidden
        val payload = buildMap<String, Any> {
            put("text", text.trim())
            if (ticketId != null) put("ticketId", ticketId) else { put("kind", kind.id); put("subject", subject.trim()) }
        }
        val result = FirebaseFunctions.getInstance(identity.app, CloudFunctions.FUNCTIONS_REGION)
            .getHttpsCallable(CloudFunctions.SEND_SUPPORT_MESSAGE).call(payload).awaitTask()
        @Suppress("UNCHECKED_CAST")
        val id = (result.data as? Map<String, Any?>)?.get("ticketId") as? String
        if (id != null) RemoteResult.Success(id) else RemoteResult.ServerError("No conversation id came back.")
    }

    override suspend fun delete(ticketId: String): RemoteResult<Unit> = guarded {
        FirebaseFunctions.getInstance(identity.app, CloudFunctions.FUNCTIONS_REGION)
            .getHttpsCallable(CloudFunctions.DELETE_SUPPORT_TICKET).call(mapOf("ticketId" to ticketId)).awaitTask()
        RemoteResult.Success(Unit)
    }

    private fun instant(value: Any?): Instant? = (value as? Timestamp)?.let { Instant.ofEpochSecond(it.seconds, it.nanoseconds.toLong()) }

    private suspend fun <T> guarded(block: suspend () -> RemoteResult<T>): RemoteResult<T> = try {
        withTimeout(20_000L) { block() }
    } catch (e: TimeoutCancellationException) {
        RemoteResult.Offline
    } catch (e: FirebaseFunctionsException) {
        when (e.code) {
            FirebaseFunctionsException.Code.RESOURCE_EXHAUSTED, FirebaseFunctionsException.Code.INVALID_ARGUMENT -> RemoteResult.Rejected(e.message ?: "Woodimension couldn't take that.")
            FirebaseFunctionsException.Code.NOT_FOUND -> RemoteResult.Rejected("That conversation isn't there any more.")
            FirebaseFunctionsException.Code.UNAVAILABLE, FirebaseFunctionsException.Code.DEADLINE_EXCEEDED -> RemoteResult.Offline
            else -> RemoteResult.ServerError(e.code.name)
        }
    } catch (e: FirebaseFirestoreException) {
        when (e.code) {
            FirebaseFirestoreException.Code.UNAVAILABLE, FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> RemoteResult.Offline
            FirebaseFirestoreException.Code.PERMISSION_DENIED -> RemoteResult.Forbidden
            // A freshly published index can take a few minutes before it can be used.
            FirebaseFirestoreException.Code.FAILED_PRECONDITION -> RemoteResult.Rejected("Woodimension is still getting ready. Your earlier conversations will show in a few minutes; you can already write a new message.")
            else -> RemoteResult.ServerError(e.code.name)
        }
    }
}
