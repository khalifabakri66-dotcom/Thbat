package com.quran.app.data.remote

import com.quran.app.domain.model.AudioTrackCandidate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

/**
 * AlQuran Cloud audio adapter.
 *
 * The provider exposes audio editions and per-ayah audio URLs. Its public edition
 * metadata does not expose a dependable riwaya field or a recording licence field.
 * Therefore this adapter validates identity, ordering, completeness and URL origin,
 * but deliberately returns candidates rather than playable/verified tracks.
 */
class AlQuranCloudAudioRepository(
    private val baseUrl: String = "https://api.alquran.cloud/v1"
) {
    suspend fun getSurahAudioCandidates(
        surahNumber: Int,
        expectedAyahs: List<ExpectedAyah>,
        editionId: String
    ): List<AudioTrackCandidate> = withContext(Dispatchers.IO) {
        require(surahNumber in 1..114)
        require(expectedAyahs.isNotEmpty())

        val edition = request("$baseUrl/edition/format/audio")
            .getJSONArray("data")
            .let { editions ->
                (0 until editions.length())
                    .map { editions.getJSONObject(it) }
                    .firstOrNull {
                        it.optString("identifier") == editionId &&
                            it.optString("format") == "audio"
                    }
            } ?: error("التسجيل المطلوب غير موجود في فهرس الإصدارات الصوتية")

        val response = request("$baseUrl/surah/$surahNumber/$editionId")
        val data = response.getJSONObject("data")
        val ayahs = data.getJSONArray("ayahs")
        require(ayahs.length() == expectedAyahs.size) {
            "عدد المقاطع الصوتية لا يطابق عدد آيات السورة"
        }

        buildList(ayahs.length()) {
            for (index in 0 until ayahs.length()) {
                val item = ayahs.getJSONObject(index)
                val expected = expectedAyahs[index]
                val verseNumber = item.getInt("numberInSurah")
                val globalNumber = item.getInt("number")
                require(verseNumber == expected.verseNumber && globalNumber == expected.globalNumber) {
                    "ترتيب أو ترقيم المقاطع الصوتية لا يطابق نص السورة"
                }

                val audioUrl = item.optString("audio")
                val uri = URI(audioUrl)
                require(uri.scheme == "https" && uri.host == "cdn.islamic.network") {
                    "مصدر رابط الصوت غير معتمد"
                }

                add(
                    AudioTrackCandidate(
                        surahNumber = surahNumber,
                        verseNumber = verseNumber,
                        globalAyahNumber = globalNumber,
                        editionId = editionId,
                        editionName = edition.optString("englishName")
                            .ifBlank { edition.optString("name") },
                        audioUrl = audioUrl,
                        sourceId = "AlQuran Cloud"
                    )
                )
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
            check(status in 200..299) { "فشل طلب الصوت (HTTP $status)" }
            val root = JSONObject(body)
            check(root.optInt("code") == 200 && root.optString("status") == "OK") {
                "أعاد مصدر الصوت استجابة غير ناجحة"
            }
            return root
        } finally {
            connection.disconnect()
        }
    }
}

data class ExpectedAyah(val verseNumber: Int, val globalNumber: Int, val mushafId: Int? = null)
