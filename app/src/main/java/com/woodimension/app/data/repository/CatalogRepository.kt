package com.woodimension.app.data.repository

import com.woodimension.app.data.content.CareContent
import com.woodimension.app.data.content.SampleCatalog
import com.woodimension.app.data.content.WoodLibrary
import com.woodimension.app.data.model.Announcement
import com.woodimension.app.data.model.CareGuide
import com.woodimension.app.data.model.CatalogProduct
import com.woodimension.app.data.model.LabsProject
import com.woodimension.app.data.model.WoodLibraryEntry

/**
 * Read-only catalogue and editorial content.
 *
 * The prototype bundles everything in the APK ([LocalCatalogRepository]). A future
 * implementation can load from a server and cache in Room without changing screens.
 */
interface CatalogRepository {
    fun products(): List<CatalogProduct>

    /**
     * Loads the full catalogue for the catalogue screen. Bundled (instant) today; a future
     * online catalogue can suspend here and throw an IOException, which the screen shows as
     * an error with a retry button.
     */
    suspend fun loadProducts(): List<CatalogProduct> = products()

    fun product(id: String): CatalogProduct?
    fun featuredProducts(): List<CatalogProduct>
    fun announcements(): List<Announcement>
    fun labs(): List<LabsProject>
    fun woodLibrary(): List<WoodLibraryEntry>
    fun wood(id: String): WoodLibraryEntry?
    fun careGuides(): List<CareGuide>
    fun careGuide(id: String): CareGuide?
}

class LocalCatalogRepository : CatalogRepository {
    override fun products() = SampleCatalog.products
    override fun product(id: String) = SampleCatalog.products.firstOrNull { it.id == id }
    override fun featuredProducts() = SampleCatalog.products.filter { it.featured }
    override fun announcements() = SampleCatalog.announcements
    override fun labs() = SampleCatalog.labs
    override fun woodLibrary() = WoodLibrary.entries
    override fun wood(id: String) = WoodLibrary.entry(id)
    override fun careGuides() = CareContent.guides
    override fun careGuide(id: String) = CareContent.guide(id)
}
