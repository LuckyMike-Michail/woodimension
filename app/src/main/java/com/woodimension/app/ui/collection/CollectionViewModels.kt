package com.woodimension.app.ui.collection

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.woodimension.app.data.model.AchievementState
import com.woodimension.app.data.model.CollectionProgress
import com.woodimension.app.data.model.CollectionViewMode
import com.woodimension.app.data.model.ProductCollections
import com.woodimension.app.data.model.RegisteredProduct
import com.woodimension.app.data.model.ShelfAppearance
import com.woodimension.app.data.preferences.ShelfArrangement
import com.woodimension.app.data.preferences.UserPreferencesRepository
import com.woodimension.app.data.repository.AchievementRepository
import com.woodimension.app.data.model.Shelf
import com.woodimension.app.data.repository.CatalogRepository
import com.woodimension.app.data.repository.CollectionRepository
import com.woodimension.app.ui.navigation.Routes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Collection filter: everything, favourites, or one shelf. */
sealed interface CollectionFilter {
    data object All : CollectionFilter
    data object Favourites : CollectionFilter
    data class OnShelf(val shelf: Shelf) : CollectionFilter
}

data class CollectionUiState(
    val all: List<RegisteredProduct> = emptyList(),
    val visible: List<RegisteredProduct> = emptyList(),
    val filter: CollectionFilter = CollectionFilter.All,
    val isLoading: Boolean = true,
    val viewMode: CollectionViewMode = CollectionViewMode.Grid,
    val shelfAppearance: ShelfAppearance = ShelfAppearance.Birch,
    /** Where each product sits on the virtual shelf. */
    val shelf: Map<Long, Int> = emptyMap(),
    val shelfLighting: Boolean = false,
    val collections: List<CollectionProgress> = emptyList(),
    val achievements: List<AchievementState> = emptyList(),
) {
    val unlockedCount: Int get() = achievements.count { it.isUnlocked }
}

class CollectionViewModel(
    collection: CollectionRepository,
    private val preferences: UserPreferencesRepository,
    achievements: AchievementRepository,
) : ViewModel() {
    private val filter = MutableStateFlow<CollectionFilter>(CollectionFilter.All)

    val uiState: StateFlow<CollectionUiState> = combine(collection.products, filter, preferences.preferences, achievements.achievements) { products, f, prefs, badges ->
        val visible = when (f) {
            CollectionFilter.All -> products
            CollectionFilter.Favourites -> products.filter { it.isFavourite }
            is CollectionFilter.OnShelf -> products.filter { it.shelf == f.shelf }
        }
        CollectionUiState(
            all = products, visible = visible, filter = f, isLoading = false,
            viewMode = prefs.collectionViewMode,
            shelfAppearance = prefs.shelfAppearance,
            // Oldest first, so new pieces join at the end of the shelf.
            shelf = ShelfArrangement.arrange(products.sortedBy { it.registeredAt }.map { it.id }, prefs.shelfSlots),
            shelfLighting = prefs.experimental.shelfLightingOn,
            collections = ProductCollections.progress(products),
            achievements = badges,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CollectionUiState())

    fun setFilter(newFilter: CollectionFilter) {
        filter.value = newFilter
    }

    fun setViewMode(mode: CollectionViewMode) {
        viewModelScope.launch { preferences.setCollectionViewMode(mode) }
    }

    fun setShelfAppearance(appearance: ShelfAppearance) {
        viewModelScope.launch { preferences.setShelfAppearance(appearance) }
    }

    /** Moves a piece on the virtual shelf (swapping with whatever was there) and saves it. */
    fun moveOnShelf(productId: Long, slot: Int) {
        val updated = ShelfArrangement.move(uiState.value.shelf, productId, slot)
        viewModelScope.launch { preferences.setShelfSlots(updated) }
    }
}

data class OwnedProductUiState(
    val product: RegisteredProduct? = null,
    val isLoading: Boolean = true,
    /** True while the product is being removed and the screen is about to close. */
    val isRemoving: Boolean = false,
    /** From the catalogue (the source of truth), or "Not published yet". */
    val dimensions: String = "Not published yet",
)

class OwnedProductViewModel(
    savedStateHandle: SavedStateHandle,
    private val collection: CollectionRepository,
    private val catalog: CatalogRepository,
    private val preferences: com.woodimension.app.data.preferences.UserPreferencesRepository,
) : ViewModel() {
    private val productId: Long = checkNotNull(savedStateHandle.get<Long>(Routes.ARG_PRODUCT_ID))
    private val removing = MutableStateFlow(false)

    val uiState: StateFlow<OwnedProductUiState> = combine(collection.product(productId), removing) { product, isRemoving ->
        OwnedProductUiState(
            product = product,
            isLoading = false,
            isRemoving = isRemoving,
            dimensions = product?.let { p -> catalog.products().firstOrNull { it.category == p.category }?.dimensionsLabel } ?: "Not published yet",
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), OwnedProductUiState())

    /** Switches care reminders on or off for this piece. Turning them on also turns on the Care reminders kind. */
    fun setCareReminder(on: Boolean) {
        val product = uiState.value.product ?: return
        viewModelScope.launch {
            collection.setCareReminder(product.id, on)
            if (on) preferences.setNotificationCategory(com.woodimension.app.data.model.NotificationCategory.CareReminders, true)
        }
    }

    /** The person did the care: the next reminder counts from now. */
    fun markCareDone() {
        val product = uiState.value.product ?: return
        viewModelScope.launch { collection.markCareDone(product.id) }
    }

    fun toggleFavourite() {
        val product = uiState.value.product ?: return
        viewModelScope.launch { collection.toggleFavourite(product.id) }
    }

    fun setShelf(shelf: Shelf?) {
        val product = uiState.value.product ?: return
        viewModelScope.launch { collection.setShelf(product.id, shelf) }
    }

    fun remove(onRemoved: () -> Unit) {
        if (removing.value) return
        removing.value = true
        viewModelScope.launch {
            // Finish the removal even if the user leaves the screen meanwhile (which clears this
            // ViewModel): they confirmed it, so it shouldn't be silently cancelled.
            withContext(NonCancellable) { collection.remove(productId) }
            onRemoved()
        }
    }
}
