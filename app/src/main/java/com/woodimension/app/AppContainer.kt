package com.woodimension.app

import android.content.Context
import com.woodimension.app.data.content.DemoCodes
import com.woodimension.app.data.local.WoodimensionDatabase
import com.woodimension.app.data.preferences.StudioDraftStore
import com.woodimension.app.data.repository.UnavailableProductCodeVerifier
import com.woodimension.app.data.preferences.UserPreferencesRepository
import com.woodimension.app.data.repository.AchievementRepository
import com.woodimension.app.data.repository.CatalogRepository
import com.woodimension.app.data.repository.CollectionRepository
import com.woodimension.app.data.repository.DefaultRegistrationRepository
import com.woodimension.app.data.repository.DemoProductCodeVerifier
import com.woodimension.app.data.repository.DesignRepository
import com.woodimension.app.data.repository.LocalCatalogRepository
import com.woodimension.app.data.repository.ProductCodeVerifier
import com.woodimension.app.data.repository.RegistrationRepository
import com.woodimension.app.data.update.UpdateChecker

/**
 * Simple manual dependency container. Swap implementations here (for example a
 * server-backed [ProductCodeVerifier]) without touching the UI layer.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    private val database: WoodimensionDatabase by lazy { WoodimensionDatabase.build(appContext) }

    val preferences: UserPreferencesRepository by lazy { UserPreferencesRepository(appContext) }
    val achievements: AchievementRepository by lazy { AchievementRepository(database.achievementDao()) }
    val catalog: CatalogRepository by lazy { LocalCatalogRepository() }
    val collection: CollectionRepository by lazy { CollectionRepository(database.registeredProductDao(), achievements) }
    val designs: DesignRepository by lazy { DesignRepository(database.designDao(), achievements) }

    /**
     * DEMONSTRATION verifier in debug and demo builds. Release builds contain no demo codes,
     * so they report that registration isn't available yet. Replace with a server-backed
     * verifier for production.
     */
    private val codeVerifier: ProductCodeVerifier by lazy {
        if (DemoCodes.records.isEmpty()) UnavailableProductCodeVerifier() else DemoProductCodeVerifier()
    }

    /** Checks GitHub for a newer release (only when the user asks). */
    val updates: UpdateChecker by lazy { UpdateChecker() }

    /** Autosaved, unsaved Creative Studio work. */
    val studioDrafts: StudioDraftStore by lazy { StudioDraftStore(appContext) }

    val registration: RegistrationRepository by lazy {
        DefaultRegistrationRepository(codeVerifier, database.registeredProductDao(), achievements)
    }
}
