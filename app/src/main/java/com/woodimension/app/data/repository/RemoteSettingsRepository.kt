package com.woodimension.app.data.repository

import com.woodimension.app.data.cloud.CloudCommunityMapper
import com.woodimension.app.data.cloud.CloudOrderMapper
import com.woodimension.app.data.model.HomeNotice
import com.woodimension.app.data.model.RemoteSettings
import com.woodimension.app.data.model.RemoteSettingsRules
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import org.json.JSONObject
import java.io.File

/** Where the switches and the version notice come from: the online backend. Throws when it can't be reached. */
fun interface RemoteSettingsSource {
    suspend fun fetch(): Pair<Map<String, Map<String, Any?>>, Map<String, Any?>?>
}

/**
 * Staff-controlled switches and the "new version" notice, kept on the phone so they work offline. It only downloads (a plain
 * read that sends nothing about the person); with no online service, or when it can't connect, everything stays off.
 */
class RemoteSettingsRepository(
    private val source: RemoteSettingsSource?,
    private val cacheFile: File?,
    private val installedVersionCode: Int,
) {
    private val state = MutableStateFlow(readCache())

    /** The cards for Home, most important first. */
    val notices: Flow<List<HomeNotice>> = state.map { RemoteSettingsRules.notices(it, installedVersionCode) }

    suspend fun refresh() {
        val s = source ?: return
        try {
            val (flags, release) = s.fetch()
            state.value = CloudCommunityMapper.settings(flags, release)
            write(flags, release)
        } catch (e: Exception) {
            // Offline or unreachable: keep what we have.
        }
    }

    private fun readCache(): RemoteSettings = try {
        val file = cacheFile
        if (file == null || !file.exists()) RemoteSettings() else {
            val root = JSONObject(file.readText())
            val flags = root.optJSONObject("flags")?.let { f -> f.keys().asSequence().associateWith { k -> CloudOrderMapper.jsonToMap(f.getJSONObject(k)) } }.orEmpty()
            CloudCommunityMapper.settings(flags, root.optJSONObject("release")?.let { CloudOrderMapper.jsonToMap(it) })
        }
    } catch (e: Exception) {
        RemoteSettings()
    }

    private fun write(flags: Map<String, Map<String, Any?>>, release: Map<String, Any?>?) {
        val file = cacheFile ?: return
        try {
            val root = JSONObject().put("flags", JSONObject().also { f -> flags.forEach { (k, v) -> f.put(k, JSONObject(v)) } })
            if (release != null) root.put("release", JSONObject(release))
            file.parentFile?.mkdirs(); file.writeText(root.toString())
        } catch (e: Exception) {
            // A cache that can't be written just means the next launch starts with everything off.
        }
    }
}
