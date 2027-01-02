package com.quran.app.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Public AlQuran Cloud API adapter.
 * Network work is always performed on Dispatchers.IO.
 * Quran text is returned verbatim from the provider; it is never normalized or rewritten.
 */
data class CloudSurah(
    val number: Int,
    val arabicName: String,
    val verseCount: Int,
    val englishName: String
)

data class CloudAyah(
    val globalNumber: Int,
    val numberInSurah: Int,
    val text: String,
    val hafsVerseNumber: Int? = null,
    val mushafId: Int? = null,
    val textSource: String = "AlQuran Cloud · quran-uthmani"
)

class AlQuranCloudRepository(
    private val baseUrl: String = "https://api.alquran.cloud/v1"
) {
    suspend fun getSurahs(): List<CloudSurah> = withContext(Dispatchers.IO) {
        val root = request("$baseUrl/surah")
        val data = root.getJSONArray("data")
        buildList(data.length()) {
            for (index in 0 until data.length()) {
                val item = data.getJSONObject(index)
                add(
                    CloudSurah(
                        number = item.getInt("number"),
                        arabicName = item.getString("name"),
                        verseCount = item.getInt("numberOfAyahs"),
                        englishName = item.optString("englishName")
                    )
                )
            }
        }.also { result ->
            require(result.size == 114 && result.map { it.number } == (1..114).toList()) {
                "AlQuran Cloud returned an incomplete or invalid surah catalogue"
            }
        }
    }

    suspend fun getSurahText(surahNumber: Int): List<CloudAyah> = withContext(Dispatchers.IO) {
        require(surahNumber in 1..114) { "Invalid surah number" }
        val root = request("$baseUrl/surah/$surahNumber/quran-uthmani")
        val data = root.getJSONObject("data")
        val ayahs = data.getJSONArray("ayahs")
        buildList(ayahs.length()) {
            for (index in 0 until ayahs.length()) {
                val item = ayahs.getJSONObject(index)
                add(
                    CloudAyah(
                        globalNumber = item.getInt("number"),
                        numberInSurah = item.getInt("numberInSurah"),
                        text = item.getString("text")
                    )
                )
            }
        }.also { result ->
            require(result.isNotEmpty() && result.size == data.getInt("numberOfAyahs")) {
                "AlQuran Cloud returned incomplete surah text"
            }
            require(result.map { it.numberInSurah } == (1..result.size).toList()) {
                "Ayah numbering is incomplete or out of order"
            }
        }
    }

    private fun request(url: String): JSONObject {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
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
            check(status in 200..299) { "AlQuran Cloud request failed (HTTP $status)" }
            val root = JSONObject(body)
            check(root.optInt("code") == 200 && root.optString("status") == "OK") {
                "AlQuran Cloud returned an unsuccessful response"
            }
            return root
        } finally {
            connection.disconnect()
        }
    }
}
