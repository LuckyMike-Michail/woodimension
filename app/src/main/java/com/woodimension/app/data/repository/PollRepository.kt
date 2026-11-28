package com.woodimension.app.data.repository

import com.woodimension.app.data.diagnostics.AppErrorLog
import com.woodimension.app.data.model.Poll
import com.woodimension.app.data.model.Vote
import com.woodimension.app.data.remote.PollService
import com.woodimension.app.data.remote.RemoteResult
import com.woodimension.app.data.remote.ServiceAvailability
import kotlinx.coroutines.CancellationException

/**
 * Community polls. Live polls and results come only from Woodimension's voting service; with
 * no service set up there are no polls, rather than made-up ones.
 */
class PollRepository(private val service: PollService) {
    val availability: ServiceAvailability get() = service.availability

    suspend fun polls(): RemoteResult<List<Poll>> = guard("Polls") { service.polls() }

    suspend fun vote(pollId: String, optionId: String): RemoteResult<Poll> = guard("Vote") { service.vote(Vote(pollId, optionId)) }

    private suspend fun <T> guard(area: String, block: suspend () -> RemoteResult<T>): RemoteResult<T> = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        AppErrorLog.record(area, e)
        RemoteResult.ServerError(e.javaClass.simpleName)
    }
}
