package com.quran.app2

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

/**
 * مصدر نص القرآن الكريم.
 *
 * ترتيب المحاولة:
 * 1) AlQuran Cloud (المصدر الأساسي).
 * 2) Quran.com API (مصدر احتياطي مستقل).
 * 3) Ayah Quran API (مصدر احتياطي مستقل).
 *
 * لا تُخزَّن النصوص محلياً هنا؛ يتم جلب السورة عند طلبها.
 */
object QuranTextRepository {
    private const val PRIMARY_BASE = "https://api.alquran.cloud/v1"
    private const val BACKUP_QURAN_COM = "https://api.quran.com/api/v4"
    private const val BACKUP_AYAH_QURAN_BASE = "https://ayahquran.com/api/v1"
    private const val EDITION = "quran-uthmani"
    private const val CONNECT_TIMEOUT_MS = 12_000
    private const val READ_TIMEOUT_MS = 18_000

    data class Ayah(
        val numberInSurah: Int,
        val text: String
    )

    data class SurahText(
        val surahNumber: Int,
        val source: String,
        val ayahs: List<Ayah>
    )

    /**
     * يجلب السورة من المصدر الأساسي، ثم ينتقل تلقائياً إلى الاحتياطيين
     * عند فشل الاتصال أو الاستجابة أو عدم صلاحية البيانات.
     */
    suspend fun getSurah(surahNumber: Int): SurahText = withContext(Dispatchers.IO) {
        require(surahNumber in 1..114) { "رقم السورة يجب أن يكون بين 1 و114" }

        val providers: List<Pair<String, () -> SurahText>> = listOf(
            "AlQuran Cloud" to { fetchAlQuranCloud(PRIMARY_BASE, surahNumber, "AlQuran Cloud") },
            "Quran.com" to { fetchQuranCom(surahNumber) },
            "Ayah Quran" to { fetchAyahQuran(surahNumber) }
        )

        val failures = mutableListOf<String>()
        for ((name, fetch) in providers) {
            try {
                val result = fetch()
                validate(result)
                return@withContext result
            } catch (error: Exception) {
                failures += "$name: ${error.message ?: "تعذّر جلب النص"}"
            }
        }
        throw IllegalStateException(
            "تعذّر جلب نص السورة من المصادر المتاحة. " + failures.joinToString(" | ")
        )
    }

    private fun fetchAlQuranCloud(baseUrl: String, surahNumber: Int, source: String): SurahText {
        val json = getJson("$baseUrl/surah/$surahNumber/$EDITION")
        check(json.optString("code") == "200") {
            json.optString("status", "استجابة غير ناجحة من المصدر")
        }
        val data = json.getJSONObject("data")
        val ayahsJson = data.getJSONArray("ayahs")
        val ayahs = buildList {
            for (index in 0 until ayahsJson.length()) {
                val item = ayahsJson.getJSONObject(index)
                add(Ayah(item.getInt("numberInSurah"), item.getString("text")))
            }
        }
        return SurahText(surahNumber, source, ayahs)
    }

    private fun fetchAyahQuran(surahNumber: Int): SurahText {
        val json = getJson("$BACKUP_AYAH_QURAN_BASE/surah/$surahNumber")
        check(json.optInt("id", -1) == surahNumber) { "رقم السورة غير مطابق في Ayah Quran" }
        val verses = json.getJSONArray("verses")
        val ayahs = buildList {
            for (index in 0 until verses.length()) {
                val verse = verses.getJSONObject(index)
                add(Ayah(verse.getInt("number"), verse.getString("text_uthmani")))
            }
        }
        return SurahText(surahNumber, "Ayah Quran", ayahs)
    }

    /**
     * Quran.com يقسّم الآيات إلى صفحات؛ نجمع الصفحات كلها قبل إرجاع السورة.
     * نطلب text_uthmani تحديداً حتى لا نخلط بين أنماط الرسم.
     */
    private fun fetchQuranCom(surahNumber: Int): SurahText {
        val ayahs = mutableListOf<Ayah>()
        var page = 1
        var totalPages = 1

        do {
            val endpoint = "$BACKUP_QURAN_COM/verses/by_chapter/$surahNumber" +
                "?language=ar&words=false&per_page=50&page=$page&fields=text_uthmani"
            val json = getJson(endpoint)
            val verses = json.getJSONArray("verses")
            for (index in 0 until verses.length()) {
                val verse = verses.getJSONObject(index)
                val verseKey = verse.getString("verse_key")
                val numberInSurah = verseKey.substringAfter(':').toInt()
                val text = verse.optString("text_uthmani")
                check(text.isNotBlank()) { "نص آية فارغ في Quran.com: $verseKey" }
                ayahs += Ayah(numberInSurah, text)
            }
            val pagination = json.optJSONObject("pagination")
            totalPages = pagination?.optInt("total_pages", page) ?: page
            page++
        } while (page <= totalPages)

        return SurahText(surahNumber, "Quran.com", ayahs)
    }

    private fun getJson(endpoint: String): JSONObject {
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "Thbat-Quran-Android")
        }
        try {
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.use { input ->
                BufferedReader(InputStreamReader(input, Charsets.UTF_8)).use { it.readText() }
            }.orEmpty()
            check(status in 200..299) { "HTTP $status: ${body.take(180)}" }
            return JSONObject(body)
        } finally {
            connection.disconnect()
        }
    }

    private fun validate(result: SurahText) {
        check(result.ayahs.isNotEmpty()) { "المصدر أعاد سورة بلا آيات" }
        check(result.ayahs.all { it.numberInSurah > 0 && it.text.isNotBlank() }) {
            "بيانات الآيات غير مكتملة"
        }
        check(result.ayahs.map { it.numberInSurah } == (1..result.ayahs.size).toList()) {
            "ترقيم الآيات غير متسلسل أو توجد آيات مفقودة"
        }
    }
}
