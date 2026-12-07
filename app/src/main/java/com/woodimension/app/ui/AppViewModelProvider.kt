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
import com.woodimension.app.ui.orders.OrderDetailViewModel
import com.woodimension.app.ui.orders.OrdersViewModel
import com.woodimension.app.ui.profile.AchievementDetailViewModel
import com.woodimension.app.ui.studio.DesignReviewViewModel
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
                container().catalog, container().preferences, container().polls, container().remoteSettings,
                container().orders,
            )
        }
        initializer { CollectionViewModel(container().collection, container().preferences, container().achievements) }
        initializer { OwnedProductViewModel(createSavedStateHandle(), container().collection, container().catalog, container().preferences) }
        initializer { OrdersViewModel(container().orders, container().designs) }
        initializer { OrderDetailViewModel(createSavedStateHandle(), container().orders) }
        initializer { DesignReviewViewModel(createSavedStateHandle(), container().designs, container().catalog, container().orders) }
        initializer { AchievementDetailViewModel(createSavedStateHandle(), container().achievements) }
        initializer { RegisterViewModel(container().registration) }
        initializer { com.woodimension.app.ui.collection.GiveGiftViewModel(createSavedStateHandle(), container().collection, container().gifts) }
        initializer { com.woodimension.app.ui.collection.ReceiveGiftViewModel(container().gifts) }
        initializer { com.woodimension.app.ui.collection.TagPassportViewModel(createSavedStateHandle(), container().collection) }
        initializer { com.woodimension.app.ui.profile.UpdateChangesViewModel(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as Application, container().updates) }
        initializer { com.woodimension.app.ui.profile.YourDataViewModel(container().backup, container().designs) }
        initializer { ProductDetailViewModel(createSavedStateHandle(), container().catalog) }
        initializer { CatalogueViewModel(container().catalog) }
        initializer { com.woodimension.app.ui.profile.SupportViewModel(container().support) }
        initializer { LabsViewModel(container().catalog, container().preferences, container().polls) }
        initializer { StudioViewModel(createSavedStateHandle(), container().designs, container().studioDrafts) }
        initializer { com.woodimension.app.ui.studio.CompareDesignsViewModel(container().designs) }
        initializer {
            val c = container()
            DiscoverViewModel(c.catalog, c.preferences, c.achievements) { c.evaluator.refresh() }
        }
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
                container().updateReminders,
                container().preferences,
            )
        }
        initializer {
            ProfileViewModel(
                container().preferences, container().collection, container().designs, container().achievements,
                container().studioDrafts, container().orders,
            )
        }
    }
}

private fun CreationExtras.container(): AppContainer =
    (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as WoodimensionApplication).container
