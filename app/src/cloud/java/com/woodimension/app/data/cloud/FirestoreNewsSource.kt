package com.woodimension.app.data.cloud

import com.google.firebase.Timestamp
import com.google.firebase.firestore.Source
import com.woodimension.app.data.repository.NewsSource
import com.woodimension.shared.Collections
import kotlinx.coroutines.withTimeout

/** Reads the news posts Woodimension has published and whose time has come (the rules let anyone read those, and only those). */
class FirestoreNewsSource(private val identity: FirebaseGuestIdentity) : NewsSource {
    override suspend fun published(): List<Pair<String, Map<String, Any?>>> = withTimeout(15_000L) {
        // A minute early, so a phone whose clock runs a little fast isn't refused by the rule `publishAt <= request.time`.
        val notAfter = Timestamp(java.util.Date(System.currentTimeMillis() - 60_000L))
        identity.firestore.collection(Collections.ANNOUNCEMENTS)
            .whereEqualTo("status", "published")
            .whereLessThanOrEqualTo("publishAt", notAfter)
            .get(Source.SERVER)
            .awaitTask()
            .documents
            // Only plain text and flags are kept, so the saved copy is simple JSON.
            .map { d -> d.id to d.data.orEmpty().filterValues { it is String || it is Boolean || it is Number } }
    }
}
