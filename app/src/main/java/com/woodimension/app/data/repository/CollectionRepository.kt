package com.woodimension.app.data.repository

import com.woodimension.app.data.local.RegisteredProductDao
import com.woodimension.app.data.local.RegisteredProductEntity
import com.woodimension.app.data.model.AchievementId
import com.woodimension.app.data.model.ProductCategory
import com.woodimension.app.data.model.RegisteredProduct
import com.woodimension.app.data.model.Shelf
import com.woodimension.app.data.model.VerificationSource
import com.woodimension.app.data.model.WoodType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDate

class CollectionRepository(
    private val dao: RegisteredProductDao,
    private val achievements: AchievementRepository,
) {
    val products: Flow<List<RegisteredProduct>> = dao.observeAll().map { list -> list.map { it.toDomain() } }

    fun product(id: Long): Flow<RegisteredProduct?> = dao.observeById(id).map { it?.toDomain() }

    suspend fun setShelf(id: Long, shelf: Shelf?) {
        dao.updateShelf(id, shelf?.id)
        refreshCuratorProgress()
    }

    suspend fun setFavourite(id: Long, favourite: Boolean) {
        dao.updateFavourite(id, favourite)
        refreshCuratorProgress()
    }

    suspend fun toggleFavourite(id: Long) {
        dao.toggleFavourite(id)
        refreshCuratorProgress()
    }

    suspend fun remove(id: Long) {
        dao.delete(id)
        // Keep Curator progress in step with what's still organised (an unlocked badge stays unlocked).
        refreshCuratorProgress()
    }

    suspend fun clear() = dao.clear()

    /** Everything registered, once (for working out badges). */
    suspend fun snapshot(): List<RegisteredProduct> = products.first()

    private suspend fun refreshCuratorProgress() {
        achievements.setProgress(AchievementId.Curator, dao.countOrganised())
    }
}

internal fun RegisteredProductEntity.toDomain() = RegisteredProduct(
    id = id,
    registrationCode = registrationCode,
    productName = productName,
    category = ProductCategory.fromId(categoryId) ?: ProductCategory.Keychain,
    modelNumber = modelNumber,
    woodType = WoodType.fromId(woodTypeId),
    manufacturingDate = manufacturedEpochDay?.let(LocalDate::ofEpochDay),
    registeredAt = Instant.ofEpochMilli(registeredAt),
    personalisation = personalisation,
    shelf = Shelf.fromId(shelfId),
    isFavourite = isFavourite,
    verificationSource = VerificationSource.fromId(verificationSource),
    serialNumber = serialNumber,
)
