package com.quran.app.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Full metadata for one Arabic audio edition returned by AlQuran Cloud.
 *
 * riwayaId is intentionally not inferred: the provider's edition catalogue
 * does not expose a riwaya field. rawDataJson preserves every provider field.
 */
data class AudioReciterEdition(
    val identifier: String,
    val name: String,
    val englishName: String,
    val language: String,
    val format: String = "audio",
    val type: String,
    val direction: String? = null,
    val rawDataJson: String = "{}",
    val riwayaId: String? = null,
    val riwayaEvidence: String? = null,
    val sourceId: String = "AlQuran Cloud",
    val surahNumbers: List<Int> = emptyList(),
    val surahAudioUrls: Map<Int, String> = emptyMap(),
    val ayahAudioUrlsBySurah: Map<Int, List<String>> = emptyMap(),
    val recitationStyle: String? = null
) {
    val displayName: String
        get() = name.ifBlank { englishName.ifBlank { identifier } }
}

/**
 * Imports every Arabic audio edition exposed by AlQuran Cloud, regardless of
 * the provider's audio type (for example versebyverse or translation).
 *
 * The provider's order is preserved exactly. The API does not publish
 * recitation-riwaya metadata, so riwayaId and riwayaEvidence remain null
 * until independently verified evidence is added to the catalogue.
 */
class AlQuranCloudRecitersRepository(
    private val baseUrl: String = "https://api.alquran.cloud/v1"
) {
    suspend fun getArabicVerseByVerseEditions(): List<AudioReciterEdition> =
        getArabicAudioEditions()

    suspend fun getArabicAudioEditions(): List<AudioReciterEdition> =
        withContext(Dispatchers.IO) {
            val connection = (URL(
                "$baseUrl/edition?format=audio&language=ar"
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

                        // Keep all Arabic audio editions, not only verse-by-verse entries.
                        if (identifier.isNotBlank() && language == "ar" && format == "audio") {
                            add(
                                AudioReciterEdition(
                                    identifier = identifier,
                                    name = item.optString("name").takeUnless { it == "null" }.orEmpty(),
                                    englishName = item.optString("englishName").takeUnless { it == "null" }.orEmpty(),
                                    language = language,
                                    format = format,
                                    type = type,
                                    direction = item.optString("direction")
                                        .takeUnless { it.isBlank() || it == "null" },
                                    rawDataJson = item.toString()
                                )
                            )
                        }
                    }
                }.also { editions ->
                    check(editions.isNotEmpty()) {
                        "لم يُرجع المصدر أي إصدارات صوتية عربية متاحة"
                    }
                    check(editions.map { it.identifier }.distinct().size == editions.size) {
                        "أعاد المصدر معرّفات إصدارات صوتية مكررة"
                    }
                }
            } finally {
                connection.disconnect()
            }
        }
}
