package com.quran.app.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Live Arabic verse-by-verse audio edition catalogue from AlQuran Cloud.
 * The order returned by the provider is preserved exactly; no popularity
 * ranking or local sorting is applied.
 */
data class AudioReciterEdition(
    val identifier: String,
    val name: String,
    val englishName: String,
    val language: String,
    val type: String
) {
    val displayName: String
        get() = name.ifBlank { englishName.ifBlank { identifier } }
}

class AlQuranCloudRecitersRepository(
    private val baseUrl: String = "https://api.alquran.cloud/v1"
) {
    suspend fun getArabicVerseByVerseEditions(): List<AudioReciterEdition> =
        withContext(Dispatchers.IO) {
            val connection = (URL(
                "$baseUrl/edition?format=audio&language=ar&type=versebyverse"
            ).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 12_000
                readTimeout = 20_000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "QuranKareem-Android/0.1")
            }
            try {
                val status = connection.responseCode
                val stream = if (status in 200..299) connection.inputStream else connection.errorStream
                val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                check(status in 200..299) { "تعذر جلب قائمة القراء (HTTP $status)" }
                val root = JSONObject(body)
                check(root.optInt("code") == 200 && root.optString("status") == "OK") {
                    "أعاد مصدر القراء استجابة غير ناجحة"
                }
                val data = root.getJSONArray("data")
                buildList(data.length()) {
                    for (index in 0 until data.length()) {
                        val item = data.getJSONObject(index)
                        val identifier = item.optString("identifier").trim()
                        val language = item.optString("language").trim()
                        val format = item.optString("format").trim()
                        val type = item.optString("type").trim()
                        // Defensively validate the provider filter without reordering its results.
                        if (identifier.isNotBlank() && language == "ar" &&
                            (format.isBlank() || format == "audio") && type == "versebyverse"
                        ) {
                            add(
                                AudioReciterEdition(
                                    identifier = identifier,
                                    name = item.optString("name").takeUnless { it == "null" }.orEmpty(),
                                    englishName = item.optString("englishName").takeUnless { it == "null" }.orEmpty(),
                                    language = language,
                                    type = type
                                )
                            )
                        }
                    }
                }.also { editions ->
                    check(editions.isNotEmpty()) { "لم يُرجع المصدر أي إصدارات صوتية عربية متاحة" }
                    check(editions.map { it.identifier }.distinct().size == editions.size) {
                        "أعاد المصدر معرّفات إصدارات صوتية مكررة"
                    }
                }
            } finally {
                connection.disconnect()
            }
        }
}
