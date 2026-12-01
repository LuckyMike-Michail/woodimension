package com.woodimension.app.data.cloud

import com.google.android.gms.tasks.Task
import com.google.firebase.firestore.Source
import com.woodimension.app.data.repository.ProductSource
import com.woodimension.shared.Collections
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeout
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Reads the products Woodimension has published (the rules let anyone read those, and only those). */
class FirestoreProductSource(private val identity: FirebaseGuestIdentity) : ProductSource {
    override suspend fun published(): List<Pair<String, Map<String, Any?>>> = withTimeout(15_000L) {
        identity.firestore.collection(Collections.PRODUCTS)
            .whereEqualTo("status", "published")
            .get(Source.SERVER)
            .await()
            .documents
            .map { it.id to it.data.orEmpty() }
    }

    private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { c ->
        addOnSuccessListener { c.resume(it) }
        addOnFailureListener { c.resumeWithException(it) }
        addOnCanceledListener { c.cancel() }
    }
}
