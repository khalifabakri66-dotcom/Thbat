package com.quran.app.data.download

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.quran.app.domain.model.AppDownload
import com.quran.app.domain.model.DownloadStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.downloadStore by preferencesDataStore(name = "quran_download_registry")
private val REGISTRY = stringPreferencesKey("downloads_v1")

class DownloadRegistryRepository(context: Context) {
    private val store = context.applicationContext.downloadStore

    val downloads: Flow<List<AppDownload>> = store.data.map { prefs ->
        decode(prefs[REGISTRY].orEmpty())
    }

    suspend fun get(id: String): AppDownload? = downloads.map { list -> list.firstOrNull { it.id == id } }
        .let { flow -> kotlinx.coroutines.flow.first(flow) }

    suspend fun upsert(item: AppDownload) {
        store.edit { prefs ->
            val items = decode(prefs[REGISTRY].orEmpty()).associateBy { it.id }.toMutableMap()
            items[item.id] = item
            prefs[REGISTRY] = encode(items.values.sortedByDescending { it.createdAt })
        }
    }

    suspend fun update(id: String, transform: (AppDownload) -> AppDownload) {
        store.edit { prefs ->
            val items = decode(prefs[REGISTRY].orEmpty()).map { if (it.id == id) transform(it) else it }
            prefs[REGISTRY] = encode(items)
        }
    }

    suspend fun remove(id: String) {
        store.edit { prefs ->
            prefs[REGISTRY] = encode(decode(prefs[REGISTRY].orEmpty()).filterNot { it.id == id })
        }
    }

    private fun encode(items: List<AppDownload>) = JSONArray().apply {
        items.forEach { item ->
            put(JSONObject().apply {
                put("id", item.id); put("title", item.title); put("fileName", item.fileName)
                put("url", item.url); put("sha256", item.sha256); put("expectedBytes", item.expectedBytes)
                put("downloadedBytes", item.downloadedBytes); put("status", item.status.name)
                put("localPath", item.localPath); put("error", item.error); put("createdAt", item.createdAt)
            })
        }
    }.toString()

    private fun decode(raw: String): List<AppDownload> = runCatching {
        val array = JSONArray(raw)
        (0 until array.length()).map { i ->
            val o = array.getJSONObject(i)
            AppDownload(
                id = o.getString("id"), title = o.getString("title"), fileName = o.getString("fileName"),
                url = o.getString("url"), sha256 = o.getString("sha256"),
                expectedBytes = o.optLong("expectedBytes", -1L), downloadedBytes = o.optLong("downloadedBytes", 0L),
                status = runCatching { DownloadStatus.valueOf(o.optString("status", "QUEUED")) }.getOrDefault(DownloadStatus.QUEUED),
                localPath = o.optString("localPath").takeIf(String::isNotBlank),
                error = o.optString("error").takeIf(String::isNotBlank), createdAt = o.optLong("createdAt", 0L)
            )
        }
    }.getOrDefault(emptyList())
}
