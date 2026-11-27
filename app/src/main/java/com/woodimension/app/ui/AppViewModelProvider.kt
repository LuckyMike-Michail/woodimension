package com.woodimension.app.ui

import android.app.Application
import androidx.lifecycle.ViewModelProvider
import com.woodimension.app.ui.profile.DiagnosticsViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.woodimension.app.AppContainer
import com.woodimension.app.WoodimensionApplication
import com.woodimension.app.ui.catalog.CatalogueViewModel
import com.woodimension.app.ui.catalog.ProductDetailViewModel
import com.woodimension.app.ui.discover.LabsViewModel
import com.woodimension.app.ui.collection.CollectionViewModel
import com.woodimension.app.ui.collection.OwnedProductViewModel
import com.woodimension.app.ui.discover.DiscoverViewModel
import com.woodimension.app.ui.home.HomeViewModel
import com.woodimension.app.ui.profile.ProfileViewModel
import com.woodimension.app.ui.profile.UpdaterViewModel
import com.woodimension.app.ui.register.RegisterViewModel
import com.woodimension.app.ui.studio.StudioViewModel

/** Creates every ViewModel with its dependencies from the [AppContainer]. */
object AppViewModelProvider {
    val Factory: ViewModelProvider.Factory = viewModelFactory {
        initializer { AppViewModel(container().preferences, container().achievements) }
        initializer {
            HomeViewModel(
                container().collection, container().achievements, container().designs,
                container().catalog, container().preferences,
            )
        }
        initializer { CollectionViewModel(container().collection) }
        initializer { OwnedProductViewModel(createSavedStateHandle(), container().collection) }
        initializer { RegisterViewModel(container().registration) }
        initializer { ProductDetailViewModel(createSavedStateHandle(), container().catalog) }
        initializer { CatalogueViewModel(container().catalog) }
        initializer { LabsViewModel(container().catalog, container().preferences) }
        initializer { StudioViewModel(createSavedStateHandle(), container().designs, container().studioDrafts) }
        initializer { DiscoverViewModel(container().catalog, container().preferences, container().achievements) }
        initializer {
            DiagnosticsViewModel(
                this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as Application,
                container().preferences, container().collection, container().designs, container().achievements,
            )
        }
        initializer {
            UpdaterViewModel(
                this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as Application,
                container().updates,
            )
        }
        initializer {
            ProfileViewModel(
                container().preferences, container().collection, container().designs, container().achievements,
                container().studioDrafts,
            )
        }
    }
}

private fun CreationExtras.container(): AppContainer =
    (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as WoodimensionApplication).container
