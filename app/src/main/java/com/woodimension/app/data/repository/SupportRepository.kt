package com.woodimension.app.data.repository

import com.woodimension.app.data.diagnostics.AppErrorLog
import com.woodimension.app.data.model.SupportMessage
import com.woodimension.app.data.model.SupportTicket
import com.woodimension.app.data.remote.RemoteResult
import com.woodimension.app.data.remote.ServiceAvailability
import com.woodimension.app.data.remote.SupportService
import com.woodimension.shared.SupportKind
import kotlinx.coroutines.CancellationException

/** Help & support. Optional messages to Woodimension; see [SupportService]. */
class SupportRepository(private val service: SupportService) {
    val availability: ServiceAvailability get() = service.availability

    suspend fun tickets(): RemoteResult<List<SupportTicket>> = guard("Support") { service.tickets() }
    suspend fun messages(ticketId: String): RemoteResult<List<SupportMessage>> = guard("Support") { service.messages(ticketId) }
    suspend fun send(ticketId: String?, kind: SupportKind, subject: String, text: String): RemoteResult<String> =
        guard("Support") { service.send(ticketId, kind, subject, text) }
    suspend fun delete(ticketId: String): RemoteResult<Unit> = guard("Support") { service.delete(ticketId) }

    private suspend fun <T> guard(area: String, block: suspend () -> RemoteResult<T>): RemoteResult<T> = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        AppErrorLog.record(area, e)
        RemoteResult.ServerError(e.javaClass.simpleName)
    }
}
