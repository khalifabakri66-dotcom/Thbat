package com.quran.app.data.remote

import android.content.Context
import androidx.core.util.AtomicFile
import com.quran.app.domain.model.VerseTafsir
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class TafsirSurahContent(val verses: List<VerseTafsir>, val fromCache: Boolean)

/** AlQuran Cloud adapter for one selected Arabic tafsir edition. */
class AlQuranCloudTafsirRepository(
    context: Context,
    val editionId: String = DEFAULT_EDITION_ID,
    private val baseUrl: String = DEFAULT_BASE_URL
) {
    init { require(editionId.matches(Regex("[A-Za-z0-9._-]{1,80}"))) }
    private val sourceId = "AlQuran Cloud · $editionId"
    private val cacheDirectory = File(context.applicationContext.filesDir, "tafsir/$editionId")

    suspend fun getSurahTafsir(surahNumber: Int, forceRefresh: Boolean = false): TafsirSurahContent = withContext(Dispatchers.IO) {
        require(surahNumber in 1..114) { "رقم السورة غير صحيح" }
        val cached = readCache(surahNumber)
        if (cached != null && !forceRefresh) return@withContext TafsirSurahContent(cached, fromCache = true)
        try {
            val root = request("$baseUrl/surah/$surahNumber/$editionId")
            val fresh = AlQuranCloudTafsirParser.parse(root, surahNumber, editionId, sourceId)
            writeCache(surahNumber, fresh)
            TafsirSurahContent(fresh, fromCache = false)
        } catch (error: Exception) {
            cached?.let { TafsirSurahContent(it, fromCache = true) } ?: throw error
        }
    }

    private fun readCache(surahNumber: Int): List<VerseTafsir>? = runCatching {
        val root = AtomicFile(cacheFile(surahNumber)).openRead().bufferedReader(Charsets.UTF_8)
            .use { JSONObject(it.readText()) }
        require(root.getString("source") == sourceId && root.getString("edition") == editionId)
        require(root.getInt("surah") == surahNumber)
        val array = root.getJSONArray("verses")
        val count = root.getInt("verseCount")
        require(count in 1..286 && array.length() == count)
        buildList(array.length()) {
            for (index in 0 until array.length()) {
                val item = array.getJSONObject(index)
                val verseNumber = item.getInt("verseNumber")
                require(verseNumber == index + 1)
                val text = item.getString("text")
                require(text.isNotBlank())
                add(VerseTafsir(surahNumber, verseNumber, text, editionId, sourceId, true))
            }
        }
    }.getOrNull()

    private fun writeCache(surahNumber: Int, verses: List<VerseTafsir>) {
        cacheDirectory.mkdirs()
        val root = JSONObject().apply {
            put("source", sourceId)
            put("edition", editionId)
            put("surah", surahNumber)
            put("verseCount", verses.size)
            put("verses", org.json.JSONArray().apply {
                verses.forEach { verse ->
                    put(JSONObject().apply {
                        put("verseNumber", verse.verseNumber)
                        put("text", verse.text)
                    })
                }
            })
        }
        val atomicFile = AtomicFile(cacheFile(surahNumber))
        val output = atomicFile.startWrite()
        try {
            output.write(root.toString().toByteArray(Charsets.UTF_8))
            atomicFile.finishWrite(output)
        } catch (error: Exception) {
            atomicFile.failWrite(output)
            throw error
        }
    }

    private fun cacheFile(surahNumber: Int) = File(cacheDirectory, "surah-$surahNumber.json")

    private fun request(url: String): JSONObject {
        require(url.startsWith("https://")) { "مصدر التفسير يجب أن يستخدم HTTPS" }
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
            check(status in 200..299) { "تعذر جلب التفسير (HTTP $status)" }
            return JSONObject(body)
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        const val DEFAULT_EDITION_ID = "ar.muyassar"
        const val DEFAULT_BASE_URL = "https://api.alquran.cloud/v1"
    }
}

/** Pure response validation, kept separate so completeness and numbering are unit-testable. */
internal object AlQuranCloudTafsirParser {
    fun parse(root: JSONObject, expectedSurah: Int, editionId: String = AlQuranCloudTafsirRepository.DEFAULT_EDITION_ID, sourceId: String = "AlQuran Cloud · $editionId"): List<VerseTafsir> {
        require(root.optInt("code") == 200 && root.optString("status") == "OK") {
            "استجابة مصدر التفسير غير ناجحة"
        }
        val data = root.getJSONObject("data")
        require(data.getInt("number") == expectedSurah) { "استجابة التفسير تخص سورة أخرى" }
        val expectedCount = data.getInt("numberOfAyahs")
        val ayahs = data.getJSONArray("ayahs")
        require(expectedCount in 1..286 && ayahs.length() == expectedCount) { "نص التفسير غير مكتمل" }
        return buildList(expectedCount) {
            for (index in 0 until ayahs.length()) {
                val item = ayahs.getJSONObject(index)
                val verseNumber = item.getInt("numberInSurah")
                require(verseNumber == index + 1) { "ترقيم آيات التفسير غير متصل" }
                val text = item.getString("text")
                require(text.isNotBlank()) { "نص تفسير الآية $verseNumber فارغ" }
                add(VerseTafsir(
                    surahNumber = expectedSurah,
                    verseNumber = verseNumber,
                    text = text,
                    edition = editionId,
                    sourceId = sourceId,
                    isVerified = true
                ))
            }
        }
    }
}
