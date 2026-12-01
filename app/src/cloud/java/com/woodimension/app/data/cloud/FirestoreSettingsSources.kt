package com.woodimension.app.data.cloud

import com.google.firebase.firestore.Source
import com.woodimension.app.data.repository.NewsSource
import com.woodimension.app.data.repository.RemoteSettingsSource
import com.woodimension.shared.Collections
import kotlinx.coroutines.withTimeout

/** Only plain text, numbers and flags are kept, so the saved copy is simple JSON. */
private fun Map<String, Any?>.plain(): Map<String, Any?> = filterValues { it is String || it is Boolean || it is Number }

/** The staff switches (featureFlags) and the new-version notice (appReleases/customer). A plain download; sends nothing about the person. */
class FirestoreSettingsSource(private val identity: FirebaseGuestIdentity) : RemoteSettingsSource {
    override suspend fun fetch(): Pair<Map<String, Map<String, Any?>>, Map<String, Any?>?> = withTimeout(15_000L) {
        val flags = identity.firestore.collection(Collections.FEATURE_FLAGS).get(Source.SERVER).awaitTask()
            .documents.associate { it.id to it.data.orEmpty().plain() }
        val release = identity.firestore.collection(Collections.APP_RELEASES).document("customer").get(Source.SERVER).awaitTask()
            .data?.plain()
        flags to release
    }
}

/** The Labs projects staff have published. */
class FirestoreLabsSource(private val identity: FirebaseGuestIdentity) : NewsSource {
    override suspend fun published(): List<Pair<String, Map<String, Any?>>> = withTimeout(15_000L) {
        identity.firestore.collection(Collections.LABS_PROJECTS).whereEqualTo("published", true).get(Source.SERVER).awaitTask()
            .documents.map { it.id to it.data.orEmpty().plain() }
            .sortedBy { (_, d) -> (d["sortOrder"] as? Number)?.toInt() ?: 0 }
    }
}
