package com.woodimension.app.data.cloud

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.woodimension.app.data.model.Poll
import com.woodimension.app.data.model.Vote
import com.woodimension.app.data.remote.PollService
import com.woodimension.app.data.remote.RemoteResult
import com.woodimension.app.data.remote.ServiceAvailability
import com.woodimension.shared.Collections
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeout
import java.time.Instant

/**
 * Community polls from the backend. One vote per customer: the vote's document id is `pollId_uid`, so a second vote is
 * a refused re-create (the rules also refuse a vote after the poll closes). Votes can't be read back by anyone but
 * their owner, and counts appear only when Woodimension publishes the results onto the poll.
 */
class FirebasePollService(private val identity: FirebaseGuestIdentity) : PollService {
    override val availability: ServiceAvailability = ServiceAvailability.Available

    override suspend fun polls(): RemoteResult<List<Poll>> = guarded {
        val uid = (identity.ensureGuest() as? GuestState.Guest)?.uid ?: return@guarded RemoteResult.Forbidden
        val docs = identity.firestore.collection(Collections.POLLS).orderBy("closesAt", Query.Direction.DESCENDING).limit(20).get(Source.SERVER).awaitTask()
        val now = Instant.now()
        val polls = coroutineScope {
            docs.documents.map { d ->
                async {
                    val mine = identity.firestore.collection(Collections.POLL_VOTES).document("${d.id}_$uid").get(Source.SERVER).awaitTask().getString("option")
                    CloudCommunityMapper.poll(d.id, d.data.orEmpty(), mine, now, ::instant)
                }
            }.awaitAll()
        }.filterNotNull()
        RemoteResult.Success(polls)
    }

    override suspend fun vote(vote: Vote): RemoteResult<Poll> = guarded {
        val uid = (identity.ensureGuest() as? GuestState.Guest)?.uid ?: return@guarded RemoteResult.Forbidden
        val voteRef = identity.firestore.collection(Collections.POLL_VOTES).document("${vote.pollId}_$uid")
        try {
            voteRef.set(mapOf("pollId" to vote.pollId, "option" to vote.optionId, "createdAt" to FieldValue.serverTimestamp())).awaitTask()
        } catch (e: FirebaseFirestoreException) {
            if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                return@guarded RemoteResult.Rejected("You've already voted in this poll, or it has just closed.")
            }
            throw e
        }
        // Read back what the server has: the poll as it now stands, with this customer's vote.
        val poll = identity.firestore.collection(Collections.POLLS).document(vote.pollId).get(Source.SERVER).awaitTask()
        CloudCommunityMapper.poll(vote.pollId, poll.data.orEmpty(), vote.optionId, Instant.now(), ::instant)
            ?.let { RemoteResult.Success(it) } ?: RemoteResult.ServerError("The poll couldn't be read back.")
    }

    private fun instant(value: Any?): Instant? = (value as? Timestamp)?.let { Instant.ofEpochSecond(it.seconds, it.nanoseconds.toLong()) }

    private suspend fun <T> guarded(block: suspend () -> RemoteResult<T>): RemoteResult<T> = try {
        withTimeout(15_000L) { block() }
    } catch (e: TimeoutCancellationException) {
        RemoteResult.Offline
    } catch (e: FirebaseFirestoreException) {
        when (e.code) {
            FirebaseFirestoreException.Code.UNAVAILABLE, FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> RemoteResult.Offline
            FirebaseFirestoreException.Code.PERMISSION_DENIED -> RemoteResult.Forbidden
            else -> RemoteResult.ServerError(e.code.name)
        }
    }
}
