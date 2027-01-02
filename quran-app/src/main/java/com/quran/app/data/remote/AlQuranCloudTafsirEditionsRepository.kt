package com.quran.app.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class TafsirEdition(val identifier: String, val name: String, val englishName: String) {
    val displayName: String get() = name.ifBlank { englishName.ifBlank { identifier } }
}

/** Fetches Arabic text tafsir editions and preserves the provider's order. */
class AlQuranCloudTafsirEditionsRepository(private val baseUrl: String = DEFAULT_BASE_URL) {
    suspend fun getArabicTafsirEditions(): List<TafsirEdition> = withContext(Dispatchers.IO) {
        AlQuranCloudTafsirEditionsParser.parse(
            request("$baseUrl/edition?format=text&language=ar&type=tafsir")
        )
    }

    private fun request(url: String): JSONObject {
        require(url.startsWith("https://"))
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12_000
            readTimeout = 20_000
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "QuranKareem-Android/0.1")
        }
        try {
            val status = connection.responseCode
            check(connection.url.protocol == "https") { "رفض التحويل إلى اتصال غير آمن" }
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            check(status in 200..299) { "تعذر تحميل قائمة التفاسير (HTTP $status)" }
            return JSONObject(body)
        } finally { connection.disconnect() }
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://api.alquran.cloud/v1"
        const val DEFAULT_EDITION_ID = "ar.muyassar"
        const val DEFAULT_EDITION_NAME = "التفسير الميسّر"
    }
}

internal object AlQuranCloudTafsirEditionsParser {
    fun parse(root: JSONObject): List<TafsirEdition> {
        require(root.optInt("code") == 200 && root.optString("status") == "OK") {
            "استجابة فهرس التفاسير غير ناجحة"
        }
        val data = root.getJSONArray("data")
        val seen = HashSet<String>()
        return buildList {
            for (index in 0 until data.length()) {
                val item = data.getJSONObject(index)
                val identifier = item.optString("identifier").trim()
                if (identifier.matches(Regex("[A-Za-z0-9._-]{1,80}")) &&
                    item.optString("language") == "ar" &&
                    item.optString("format") == "text" &&
                    item.optString("type") == "tafsir" && seen.add(identifier)
                ) {
                    add(TafsirEdition(identifier, item.optString("name").trim(), item.optString("englishName").trim()))
                }
            }
        }.also { require(it.isNotEmpty()) { "لا توجد تفاسير عربية نصية متاحة" } }
    }
}
