package com.woodimension.wear

import android.content.Context
import androidx.wear.tiles.TileService
import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.Wearable
import com.google.android.gms.wearable.WearableListenerService
import com.woodimension.shared.watch.WatchLink
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Receives the phone's messages over Wear OS's phone–watch link: a pairing attempt, a fresh copy, or "unpair".
 * Only the Woodimension phone app (same package, same signing key) can reach it; copies and unpairing are only
 * accepted from the phone this watch paired with.
 */
class PhoneListenerService : WearableListenerService() {
    override fun onRequest(nodeId: String, path: String, request: ByteArray): Task<ByteArray>? {
        if (path != WatchLink.PATH_PAIR) return null
        val answer = WatchStore.get(this).tryPair(String(request, Charsets.UTF_8), nodeId)
        return Tasks.forResult(answer.name.toByteArray(Charsets.UTF_8))
    }

    override fun onMessageReceived(event: MessageEvent) {
        val store = WatchStore.get(this)
        when (event.path) {
            WatchLink.PATH_SNAPSHOT -> if (store.receive(event.sourceNodeId, event.data)) refreshTile(this)
            WatchLink.PATH_UNPAIR -> if (event.sourceNodeId == store.state.value.pairedPhone) {
                store.forget()
                refreshTile(this)
            }
        }
    }
}

/** Asks the paired phone for a fresh copy, and tells it when the watch forgets it. */
object PhoneLink {
    /** True when the request reached the phone (the copy follows a moment later). */
    suspend fun requestSync(context: Context): Boolean {
        val phone = WatchStore.get(context).state.value.pairedPhone ?: return false
        return send(context, phone, WatchLink.PATH_SYNC_REQUEST)
    }

    /** Forgets the phone here, and tells the phone if it can be reached. */
    suspend fun forget(context: Context) {
        val store = WatchStore.get(context)
        store.state.value.pairedPhone?.let { send(context, it, WatchLink.PATH_UNPAIR) }
        store.forget()
        refreshTile(context)
    }

    /** The paired phone's name, as Wear OS knows it (e.g. "Galaxy S24"). */
    suspend fun refreshPhoneName(context: Context) {
        val store = WatchStore.get(context)
        val phone = store.state.value.pairedPhone ?: return
        val nodes = Wearable.getNodeClient(context).connectedNodes.awaitOrNull() ?: return
        nodes.firstOrNull { it.id == phone }?.displayName?.let(store::setPhoneName)
    }

    /**
     * "Open on phone": asks the paired phone to open [link] (a WatchLink product or design link) in this same app
     * (the release watch app opens the release phone app, the demo the demo). True when the phone took it.
     */
    suspend fun openOnPhone(context: Context, link: String): Boolean {
        val phone = WatchStore.get(context).state.value.pairedPhone ?: return false
        val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(link))
            .addCategory(android.content.Intent.CATEGORY_BROWSABLE)
            .setPackage(context.packageName)
        return runCatching {
            val future = androidx.wear.remote.interactions.RemoteActivityHelper(context).startRemoteActivity(intent, phone)
            suspendCancellableCoroutine { cont ->
                future.addListener({ cont.resume(runCatching { future.get() }.isSuccess) }, Runnable::run)
            }
        }.getOrDefault(false)
    }

    private suspend fun send(context: Context, node: String, path: String): Boolean =        Wearable.getMessageClient(context).sendMessage(node, path, ByteArray(0)).awaitOrNull() != null
}

/** Redraws the tile and the watch face complication (after a new copy, unpairing or a change of colours). */
fun refreshTile(context: Context) {
    runCatching { TileService.getUpdater(context).requestUpdate(OrderTileService::class.java) }
    OrderComplicationService.refresh(context)
}

/** Waits for a Play services task without another library; null if it failed. */
suspend fun <T> Task<T>.awaitOrNull(): T? = suspendCancellableCoroutine { cont ->
    addOnCompleteListener { task -> cont.resume(if (task.isSuccessful) task.result else null) }
}
