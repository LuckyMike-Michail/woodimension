package com.woodimension.app.data.repository

import com.woodimension.app.data.content.CareContent
import com.woodimension.app.data.content.SampleCatalog
import com.woodimension.app.data.content.WoodLibrary
import com.woodimension.app.data.cloud.CloudCommunityMapper
import com.woodimension.app.data.model.Announcement
import com.woodimension.app.data.model.CareGuide
import com.woodimension.app.data.model.CatalogProduct
import com.woodimension.app.data.model.LabsProject
import com.woodimension.app.data.model.WoodLibraryEntry
import com.woodimension.app.data.cloud.CloudOrderMapper
import com.woodimension.app.data.cloud.CloudProductMapper
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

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

    /** The news, updated when newer posts arrive (screens that are already open pick them up). */
    val announcementFlow: kotlinx.coroutines.flow.Flow<List<Announcement>>
        get() = kotlinx.coroutines.flow.flowOf(announcements())

    /** The Labs projects, updated when staff publish new ones. */
    val labsFlow: kotlinx.coroutines.flow.Flow<List<LabsProject>>
        get() = kotlinx.coroutines.flow.flowOf(labs())

    /** Fetches the latest news and Labs projects now, if this build has an online service. A no-op otherwise. */
    suspend fun refreshNews() {}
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

/** Where the published products come from (the online backend). Throws when it can't be reached. */
fun interface ProductSource {
    suspend fun published(): List<Pair<String, Map<String, Any?>>>
}

/** Where the published news posts come from (the online backend). Throws when it can't be reached. */
fun interface NewsSource {
    suspend fun published(): List<Pair<String, Map<String, Any?>>>
}

/**
 * The catalogue, kept up to date from the products Woodimension publishes online (Woodimension Studio), with the
 * built-in sample catalogue as the fallback.
 *
 * - Once at least one product is published online, those replace the samples.
 * - The last good copy is saved on the phone, so the catalogue is still there offline and at the next launch.
 * - If nothing is published yet, or the phone can't reach the service and has no saved copy, the samples are shown
 *   (as they always were). Wood guides, care guides and announcements stay built in.
 */
class CloudCatalogRepository(
    private val local: LocalCatalogRepository,
    private val source: ProductSource,
    private val cacheFile: File,
    private val newsSource: NewsSource? = null,
    private val newsCacheFile: File? = null,
    private val labsSource: NewsSource? = null,
    private val labsCacheFile: File? = null,
) : CatalogRepository by local {
    private val onlineLabs = kotlinx.coroutines.flow.MutableStateFlow(readLabsCache())
    override fun labs(): List<LabsProject> = onlineLabs.value.ifEmpty { local.labs() }
    override val labsFlow: kotlinx.coroutines.flow.Flow<List<LabsProject>> = onlineLabs.map { it.ifEmpty { local.labs() } }

    @Volatile private var online: List<CatalogProduct> = readCache()
    private val onlineNews = kotlinx.coroutines.flow.MutableStateFlow(readNewsCache())

    /** Woodimension's published news once there is any; the built-in posts until then, and when offline with nothing saved. */
    override fun announcements(): List<Announcement> = onlineNews.value.ifEmpty { local.announcements() }

    override val announcementFlow: kotlinx.coroutines.flow.Flow<List<Announcement>> =
        onlineNews.map { it.ifEmpty { local.announcements() } }

    override suspend fun refreshNews() = refreshNewsOnline()

    override fun products(): List<CatalogProduct> = online.ifEmpty { local.products() }
    override fun product(id: String): CatalogProduct? = products().firstOrNull { it.id == id }
    override fun featuredProducts(): List<CatalogProduct> =
        if (online.isEmpty()) local.featuredProducts() else online.take(FeaturedCount)

    override suspend fun loadProducts(): List<CatalogProduct> {
        refresh()
        return products()
    }

    /** Fetches the published products and news and keeps them. On any failure the last good copy stays. */
    suspend fun refresh() {
        refreshNewsOnline()
        try {
            val rows = source.published()
            online = rows.mapNotNull { (id, data) -> CloudProductMapper.product(id, data) }.sortedBy { it.name.lowercase() }
            writeCache(rows)
        } catch (e: Exception) {
            // Offline or not reachable: keep what we have.
        }
    }

    private suspend fun refreshLabsOnline() {
        val source = labsSource ?: return
        try {
            val rows = source.published()
            onlineLabs.value = rows.mapNotNull { (id, data) -> CloudCommunityMapper.labsProject(id, data) }
            writeRows(labsCacheFile, rows)
        } catch (e: Exception) {
            // Offline or not reachable: keep what we have.
        }
    }

    private fun readLabsCache(): List<LabsProject> = try {
        val file = labsCacheFile
        if (file == null || !file.exists()) emptyList() else {
            val array = JSONArray(file.readText())
            (0 until array.length()).mapNotNull { i ->
                val row = array.optJSONObject(i) ?: return@mapNotNull null
                CloudCommunityMapper.labsProject(row.getString("id"), CloudOrderMapper.jsonToMap(row.getJSONObject("data")))
            }
        }
    } catch (e: Exception) {
        emptyList()
    }

    private suspend fun refreshNewsOnline() {
        refreshLabsOnline()
        val source = newsSource ?: return
        try {
            val rows = source.published()
            onlineNews.value = rows.mapNotNull { (id, data) -> CloudCommunityMapper.announcement(id, data) }.sortedByDescending { it.featured }
            writeRows(newsCacheFile, rows)
        } catch (e: Exception) {
            // Offline or not reachable: keep what we have.
        }
    }

    private fun readNewsCache(): List<Announcement> = try {
        val file = newsCacheFile
        if (file == null || !file.exists()) emptyList() else {
            val array = JSONArray(file.readText())
            (0 until array.length()).mapNotNull { i ->
                val row = array.optJSONObject(i) ?: return@mapNotNull null
                CloudCommunityMapper.announcement(row.getString("id"), CloudOrderMapper.jsonToMap(row.getJSONObject("data")))
            }.sortedByDescending { it.featured }
        }
    } catch (e: Exception) {
        emptyList()
    }

    private fun writeRows(file: File?, rows: List<Pair<String, Map<String, Any?>>>) {
        if (file == null) return
        try {
            val array = JSONArray()
            rows.forEach { (id, data) -> array.put(JSONObject().put("id", id).put("data", JSONObject(data))) }
            file.parentFile?.mkdirs()
            file.writeText(array.toString())
        } catch (e: Exception) {
            // A cache that can't be written just means the next launch starts from the built-in posts.
        }
    }

    private fun readCache(): List<CatalogProduct> = try {
        if (!cacheFile.exists()) emptyList() else {
            val array = JSONArray(cacheFile.readText())
            (0 until array.length()).mapNotNull { i ->
                val row = array.optJSONObject(i) ?: return@mapNotNull null
                CloudProductMapper.product(row.getString("id"), CloudOrderMapper.jsonToMap(row.getJSONObject("data")))
            }.sortedBy { it.name.lowercase() }
        }
    } catch (e: Exception) {
        emptyList()
    }

    private fun writeCache(rows: List<Pair<String, Map<String, Any?>>>) {
        try {
            val array = JSONArray()
            rows.forEach { (id, data) -> array.put(JSONObject().put("id", id).put("data", JSONObject(data))) }
            cacheFile.parentFile?.mkdirs()
            cacheFile.writeText(array.toString())
        } catch (e: Exception) {
            // A cache that can't be written just means the next launch starts from the samples.
        }
    }

    private companion object {
        const val FeaturedCount = 6
    }
}
