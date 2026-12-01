package com.woodimension.studio.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.storage.StorageMetadata
import com.woodimension.shared.Collections
import com.woodimension.shared.ProductAvailability
import com.woodimension.shared.ProductCheck
import com.woodimension.shared.ProductDraft
import com.woodimension.shared.ProductRules
import com.woodimension.shared.ProductStatus
import com.woodimension.studio.cloud.StudioCloud
import com.woodimension.studio.cloud.await
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.time.Instant
import kotlin.math.max

/** A product as staff see it. */
data class StudioProduct(
    val id: String,
    val status: ProductStatus,
    val draft: ProductDraft,
    val photoUrl: String?,
    val updatedAt: Instant?,
) {
    companion object {
        fun fromMap(id: String, data: Map<String, Any?>, toInstant: (Any?) -> Instant?): StudioProduct? {
            val status = ProductStatus.fromId(data["status"] as? String) ?: return null
            @Suppress("UNCHECKED_CAST")
            fun strings(key: String) = (data[key] as? List<Any?>).orEmpty().filterIsInstance<String>()
            return StudioProduct(
                id = id,
                status = status,
                draft = ProductDraft(
                    name = data["name"] as? String ?: "",
                    categoryId = data["categoryId"] as? String ?: "",
                    summary = data["summary"] as? String ?: "",
                    description = data["description"] as? String ?: "",
                    priceFromCents = (data["priceFromCents"] as? Number)?.toLong(),
                    priceToCents = (data["priceToCents"] as? Number)?.toLong(),
                    woods = strings("woods"),
                    dimensions = data["dimensions"] as? String ?: "",
                    customisations = strings("customisations"),
                    manufacturingDays = (data["manufacturingDays"] as? Number)?.toInt(),
                    availability = ProductAvailability.fromId(data["availability"] as? String) ?: ProductAvailability.MadeToOrder,
                    editionSize = (data["editionSize"] as? Number)?.toInt(),
                ),
                photoUrl = data["photoUrl"] as? String,
                updatedAt = toInstant(data["updatedAt"]),
            )
        }
    }
}

sealed interface SaveResult {
    data class Saved(val id: String) : SaveResult
    data class Problem(val message: String) : SaveResult
}

/** Reads and writes the catalogue. Products are archived, never deleted (old orders refer to them). */
class ProductsRepository(private val cloud: StudioCloud) {
    private val products get() = cloud.firestore.collection(Collections.PRODUCTS)

    fun newId(): String = products.document().id

    fun products(): Flow<Loadable<List<StudioProduct>>> = callbackFlow {
        val registration = products.orderBy("updatedAt", Query.Direction.DESCENDING).addSnapshotListener { snapshot, error ->
            if (error != null) trySend(Loadable.Failed(describe(error)))
            else if (snapshot != null) trySend(Loadable.Loaded(snapshot.documents.mapNotNull { it.toProduct() }))
        }
        awaitClose { registration.remove() }
    }

    /** Creates or updates a product (new ones start as drafts). Checked here first, then again by the security rules. */
    suspend fun save(id: String, existing: StudioProduct?, draft: ProductDraft, photoUrl: String?): SaveResult {
        (ProductRules.check(draft) as? ProductCheck.Invalid)?.let { return SaveResult.Problem(it.message) }
        val fields = buildMap<String, Any?> {
            put("name", draft.name.trim())
            put("categoryId", draft.categoryId)
            put("summary", draft.summary.trim())
            put("description", draft.description.trim())
            put("priceFromCents", draft.priceFromCents)
            put("priceToCents", draft.priceToCents)
            put("woods", draft.woods)
            put("dimensions", draft.dimensions.trim())
            put("customisations", draft.customisations)
            put("availability", draft.availability.id)
            put("updatedAt", FieldValue.serverTimestamp())
            put("manufacturingDays", draft.manufacturingDays ?: FieldValue.delete().takeIf { existing != null })
            put("editionSize", draft.editionSize ?: FieldValue.delete().takeIf { existing != null })
            put("photoUrl", photoUrl ?: FieldValue.delete().takeIf { existing != null })
        }.filterValues { it != null }
        return try {
            if (existing == null) {
                products.document(id).set(fields + mapOf("status" to ProductStatus.Draft.id, "createdAt" to FieldValue.serverTimestamp())).await()
            } else {
                products.document(id).update(fields).await()
            }
            SaveResult.Saved(id)
        } catch (e: Exception) {
            SaveResult.Problem(describe(e))
        }
    }

    suspend fun setStatus(id: String, status: ProductStatus): SaveResult = try {
        products.document(id).update(mapOf("status" to status.id, "updatedAt" to FieldValue.serverTimestamp())).await()
        SaveResult.Saved(id)
    } catch (e: Exception) {
        SaveResult.Problem(describe(e))
    }

    /** Uploads a photo (shrunk to at most 1600 px, as a JPEG) and returns its address. */
    suspend fun uploadPhoto(context: Context, productId: String, uri: Uri): String {
        val bytes = withContext(Dispatchers.IO) { downscaleToJpeg(context, uri) } ?: error("That image couldn't be read.")
        val ref = cloud.storage.reference.child("products/$productId/main.jpg")
        ref.putBytes(bytes, StorageMetadata.Builder().setContentType("image/jpeg").build()).await()
        return ref.downloadUrl.await().toString()
    }

    private fun DocumentSnapshot.toProduct(): StudioProduct? {
        val data = data ?: return null
        return StudioProduct.fromMap(id, data) { (it as? Timestamp)?.let { t -> Instant.ofEpochSecond(t.seconds, t.nanoseconds.toLong()) } }
    }

    private fun describe(e: Exception): String = when ((e as? FirebaseFirestoreException)?.code) {
        FirebaseFirestoreException.Code.PERMISSION_DENIED -> "Not allowed: the server refused this change."
        FirebaseFirestoreException.Code.UNAVAILABLE -> "Couldn't reach the backend. Check the connection."
        else -> e.message?.take(160) ?: "Something went wrong."
    }

    companion object {
        fun downscaleToJpeg(context: Context, uri: Uri, maxSide: Int = 1600): ByteArray? {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) } ?: return null
            if (bounds.outWidth <= 0) return null
            var sample = 1
            while (max(bounds.outWidth, bounds.outHeight) / sample > maxSide * 2) sample *= 2
            val decoded = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            } ?: return null
            val scale = maxSide.toFloat() / max(decoded.width, decoded.height)
            val scaled = if (scale < 1f) Bitmap.createScaledBitmap(decoded, (decoded.width * scale).toInt(), (decoded.height * scale).toInt(), true) else decoded
            return ByteArrayOutputStream().also { scaled.compress(Bitmap.CompressFormat.JPEG, 85, it) }.toByteArray()
        }
    }
}
