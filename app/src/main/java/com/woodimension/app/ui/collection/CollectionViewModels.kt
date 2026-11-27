package com.woodimension.app.ui.collection

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.woodimension.app.data.model.RegisteredProduct
import com.woodimension.app.data.model.Shelf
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
)

class CollectionViewModel(collection: CollectionRepository) : ViewModel() {
    private val filter = MutableStateFlow<CollectionFilter>(CollectionFilter.All)

    val uiState: StateFlow<CollectionUiState> = combine(collection.products, filter) { products, f ->
        val visible = when (f) {
            CollectionFilter.All -> products
            CollectionFilter.Favourites -> products.filter { it.isFavourite }
            is CollectionFilter.OnShelf -> products.filter { it.shelf == f.shelf }
        }
        CollectionUiState(all = products, visible = visible, filter = f, isLoading = false)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CollectionUiState())

    fun setFilter(newFilter: CollectionFilter) {
        filter.value = newFilter
    }
}

data class OwnedProductUiState(
    val product: RegisteredProduct? = null,
    val isLoading: Boolean = true,
    /** True while the product is being removed and the screen is about to close. */
    val isRemoving: Boolean = false,
)

class OwnedProductViewModel(
    savedStateHandle: SavedStateHandle,
    private val collection: CollectionRepository,
) : ViewModel() {
    private val productId: Long = checkNotNull(savedStateHandle.get<Long>(Routes.ARG_PRODUCT_ID))
    private val removing = MutableStateFlow(false)

    val uiState: StateFlow<OwnedProductUiState> = combine(collection.product(productId), removing) { product, isRemoving ->
        OwnedProductUiState(product = product, isLoading = false, isRemoving = isRemoving)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), OwnedProductUiState())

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
