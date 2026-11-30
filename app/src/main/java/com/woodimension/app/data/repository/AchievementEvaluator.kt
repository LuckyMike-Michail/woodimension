package com.woodimension.app.data.repository

import com.woodimension.app.data.care.CareReminderRules
import com.woodimension.app.data.model.AchievementId
import com.woodimension.app.data.model.CareGuide
import com.woodimension.app.data.model.Order
import com.woodimension.app.data.model.OrderStage
import com.woodimension.app.data.model.ProductCollections
import com.woodimension.app.data.model.RegisteredProduct
import com.woodimension.app.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.flow.first

/**
 * The unlock conditions that depend on everything the customer has, as pure functions. Each
 * looks at the current facts (not at how many times something was done), so repeating an
 * action can't unlock or count anything twice.
 */
object AchievementRules {
    /** Material Explorer progress: how many different woods the registered products use. */
    fun distinctMaterials(products: List<RegisteredProduct>): Int = products.map { it.woodType }.distinct().size

    /** Personal Touch: a registered product with personalisation on its certificate. */
    fun hasPersonalisedProduct(products: List<RegisteredProduct>): Boolean = products.any { it.isPersonalised }

    /** Collection Complete: one of each product in at least one official collection. */
    fun hasCompleteCollection(products: List<RegisteredProduct>): Boolean =
        ProductCollections.progress(products).any { it.isComplete }

    /**
     * From Concept to Reality: a real order (not a demo sample), confirmed by Woodimension as
     * collected, that wasn't cancelled.
     */
    fun hasCompletedRealOrder(orders: List<Order>): Boolean =
        orders.any { !it.isSample && it.stage == OrderStage.Collected && it.issue == null }

    /** Wood Care Expert: every step of every care guide ticked off. */
    fun allCareGuidesComplete(guides: List<CareGuide>, completedSteps: Set<String>): Boolean =
        guides.isNotEmpty() && guides.all { guide -> guide.steps.indices.all { "${guide.id}:$it" in completedSteps } }
}

/**
 * Checks the badges that depend on the whole collection, orders and learning progress, and
 * unlocks any that are now earned. Run after registering, after orders refresh, after a care
 * step is ticked, and once at start-up (so badges earned before an update are recognised).
 * Unlocked badges are never taken away.
 */
class AchievementEvaluator(
    private val achievements: AchievementRepository,
    private val collection: CollectionRepository,
    private val orders: () -> kotlinx.coroutines.flow.Flow<List<Order>>,
    private val preferences: UserPreferencesRepository,
    private val careGuides: () -> List<CareGuide>,
) {
    suspend fun refresh() {
        val products = collection.snapshot()
        achievements.setProgress(AchievementId.MaterialExplorer, AchievementRules.distinctMaterials(products))
        if (AchievementRules.hasPersonalisedProduct(products)) achievements.unlock(AchievementId.PersonalTouch)
        if (AchievementRules.hasCompleteCollection(products)) achievements.unlock(AchievementId.CollectionComplete)
        refreshOrders(orders().first())
        val steps = preferences.preferences.first().completedCareSteps
        if (AchievementRules.allCareGuidesComplete(careGuides(), steps)) achievements.unlock(AchievementId.WoodCareExpert)
        // Following care reminders counts too: care marked as done on enough pieces earns it as well.
        if (CareReminderRules.countsTowardExpert(collection.totalCareDone())) achievements.unlock(AchievementId.WoodCareExpert)
    }

    suspend fun refreshOrders(current: List<Order>) {
        if (AchievementRules.hasCompletedRealOrder(current)) achievements.unlock(AchievementId.ConceptToReality)
    }
}
