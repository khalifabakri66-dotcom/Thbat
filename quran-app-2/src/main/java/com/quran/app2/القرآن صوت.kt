package com.quran.app2

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

/**
 * مصادر الصوت القرآني، وكل عنصر AudioSegment يمثل ملفاً مستقلاً لآية واحدة.
 *
 * 1) AlQuran Cloud: المصدر الأساسي.
 * 2) Quranpedia API: احتياطي، ويوفر ملفات MP3 منفصلة لكل آية دون مفتاح API.
 * 3) Quran Foundation API: احتياطي ثانٍ، ويوفر رابطاً مستقلاً لكل آية.
 *
 * لا تُقبل ملفات السورة الواحدة بديلاً عن ملفات الآيات المنفصلة.
 */
object QuranAudioRepository {
    private const val ALQURAN_BASE = "https://api.alquran.cloud/v1"
    private const val QURANPEDIA_BASE = "https://api.quranpedia.net/v2"
    private const val QURAN_FOUNDATION_BASE = "https://apis.quran.foundation/content/api/v4"
    private const val CONNECT_TIMEOUT_MS = 12_000
    private const val READ_TIMEOUT_MS = 20_000

    // تُضبط بيانات Quran Foundation من إعدادات البناء الآمنة، ولا تُحفظ داخل المستودع.
    @Volatile private var qfClientId: String? = null
    @Volatile private var qfAccessToken: String? = null

    fun configureQuranFoundation(clientId: String?, accessToken: String?) {
        qfClientId = clientId?.takeIf { it.isNotBlank() }
        qfAccessToken = accessToken?.takeIf { it.isNotBlank() }
    }

    enum class Provider { ALQURAN_CLOUD, QURANPEDIA, QURAN_FOUNDATION }

    data class Reciter(
        val id: String,
        val name: String,
        val provider: Provider,
        val editionIdentifier: String? = null
    )

    data class AudioSegment(
        val ayahNumber: Int,
        val url: String
    )

    data class SurahAudio(
        val surahNumber: Int,
        val reciterName: String,
        val provider: Provider,
        val segments: List<AudioSegment>
    )

    /**
     * يعيد قائمة القراء من المصدر الأساسي، ثم Quranpedia، ثم Quran Foundation
     * إذا تم إعداد بيانات الوصول الخاصة به.
     */
    suspend fun getReciters(): List<Reciter> = withContext(Dispatchers.IO) {
        val loaders = listOf<() -> List<Reciter>>(
            { loadAlQuranCloudReciters() },
            { loadQuranpediaReciters() },
            { loadQuranFoundationReciters() }
        )
        val errors = mutableListOf<String>()
        for (loader in loaders) {
            try {
                val list = loader()
                if (list.isNotEmpty()) return@withContext list
            } catch (error: Exception) {
                errors += (error.message ?: "تعذّر تحميل القراء")
            }
        }
        throw IllegalStateException("تعذّر تحميل قائمة القراء: ${errors.joinToString(" | ")}")
    }

    /**
     * يجرب المصادر الثلاثة بالترتيب. عند الانتقال لمصدر احتياطي يبحث عن
     * القارئ نفسه بالاسم؛ ولا يستبدله بقارئ آخر عند عدم العثور عليه.
     */
    suspend fun getSurahAudio(surahNumber: Int, reciter: Reciter): SurahAudio =
        withContext(Dispatchers.IO) {
            require(surahNumber in 1..114) { "رقم السورة يجب أن يكون بين 1 و114" }
            val attempts = listOf<() -> SurahAudio>(
                { fetchAlQuranCloud(surahNumber, reciter) },
                { fetchQuranpedia(surahNumber, reciter.name) },
                { fetchQuranFoundation(surahNumber, reciter.name) }
            )
            val errors = mutableListOf<String>()
            for (attempt in attempts) {
                try {
                    val audio = attempt()
                    validateAyahByAyah(audio)
                    return@withContext audio
                } catch (error: Exception) {
                    errors += (error.message ?: "تعذّر جلب الصوت")
                }
            }
            throw IllegalStateException(
                "تعذّر جلب تسجيل آية بآية لهذا القارئ من المصادر الثلاثة: " +
                    errors.joinToString(" | ")
            )
        }

    private fun loadAlQuranCloudReciters(): List<Reciter> {
        val root = getJson("$ALQURAN_BASE/edition/format/audio")
        check(root.optString("code") == "200") { "استجابة AlQuran Cloud غير ناجحة" }
        val data = root.getJSONArray("data")
        return buildList {
            for (i in 0 until data.length()) {
                val item = data.getJSONObject(i)
                val identifier = item.optString("identifier")
                if (identifier.isNotBlank()) add(
                    Reciter(
                        identifier,
                        item.optString("name").ifBlank { item.optString("englishName", identifier) },
                        Provider.ALQURAN_CLOUD,
                        identifier
                    )
                )
            }
        }
    }

    private fun fetchAlQuranCloud(surahNumber: Int, reciter: Reciter): SurahAudio {
        val edition = reciter.editionIdentifier
            ?: error("إصدار القارئ غير موجود في AlQuran Cloud")
        val root = getJson("$ALQURAN_BASE/surah/$surahNumber/$edition")
        check(root.optString("code") == "200") { "تعذّر جلب آيات الصوت من AlQuran Cloud" }
        val ayahs = root.getJSONObject("data").getJSONArray("ayahs")
        val segments = buildList {
            for (i in 0 until ayahs.length()) {
                val ayah = ayahs.getJSONObject(i)
                val url = ayah.optString("audio")
                if (url.startsWith("https://")) {
                    add(AudioSegment(ayah.getInt("numberInSurah"), url))
                }
            }
        }
        return SurahAudio(surahNumber, reciter.name, Provider.ALQURAN_CLOUD, segments)
    }

    private fun loadQuranpediaReciters(): List<Reciter> {
        val root = getJson("$QURANPEDIA_BASE/recitations?files=ayah")
        val data = root.optJSONArray("data") ?: JSONArray()
        return buildList {
            for (i in 0 until data.length()) {
                val item = data.getJSONObject(i)
                val id = item.optInt("id", -1)
                val template = item.optString("audio_url_template")
                if (id > 0 && item.optString("files") == "ayah" && template.isNotBlank()) {
                    add(
                        Reciter(
                            id.toString(),
                            item.optString("reciter_ar").ifBlank { item.optString("name_ar") },
                            Provider.QURANPEDIA
                        )
                    )
                }
            }
        }
    }

    private fun fetchQuranpedia(surahNumber: Int, requestedName: String): SurahAudio {
        val root = getJson("$QURANPEDIA_BASE/recitations?files=ayah")
        val data = root.optJSONArray("data") ?: JSONArray()
        val match = findMatchingRecitation(data, requestedName)
            ?: error("القارئ نفسه غير متاح في Quranpedia بصوت آية بآية")
        val template = match.optString("audio_url_template")
        check(template.isNotBlank() && match.optString("files") == "ayah") {
            "Quranpedia لا يوفر ملفات آيات منفصلة لهذا الإصدار"
        }
        val segments = buildList {
            for (ayah in 1..SURAH_AYAH_COUNTS[surahNumber - 1]) {
                val url = template
                    .replace("{surah:3}", surahNumber.toString().padStart(3, '0'))
                    .replace("{ayah:3}", ayah.toString().padStart(3, '0'))
                check(!url.contains("{")) { "قالب رابط آية غير مدعوم في Quranpedia" }
                add(AudioSegment(ayah, url))
            }
        }
        return SurahAudio(
            surahNumber,
            match.optString("reciter_ar").ifBlank { requestedName },
            Provider.QURANPEDIA,
            segments
        )
    }

    private fun loadQuranFoundationReciters(): List<Reciter> {
        val root = qfGetJson("$QURAN_FOUNDATION_BASE/resources/recitations?language=ar")
        val data = root.optJSONArray("recitations") ?: JSONArray()
        return buildList {
            for (i in 0 until data.length()) {
                val item = data.getJSONObject(i)
                val id = item.optInt("id", -1)
                if (id > 0) add(
                    Reciter(id.toString(), item.optString("reciter_name"), Provider.QURAN_FOUNDATION)
                )
            }
        }
    }

    private fun fetchQuranFoundation(surahNumber: Int, requestedName: String): SurahAudio {
        val root = qfGetJson("$QURAN_FOUNDATION_BASE/resources/recitations?language=ar")
        val recitations = root.optJSONArray("recitations") ?: JSONArray()
        val match = findMatchingRecitation(recitations, requestedName)
            ?: error("القارئ نفسه غير متاح في Quran Foundation")
        val recitationId = match.optInt("id", -1)
        check(recitationId > 0) { "معرّف التلاوة غير صالح في Quran Foundation" }

        val segments = mutableListOf<AudioSegment>()
        var page = 1
        var totalPages = 1
        do {
            val endpoint = "$QURAN_FOUNDATION_BASE/recitations/$recitationId/by_chapter/$surahNumber" +
                "?page=$page&per_page=50"
            val response = qfGetJson(endpoint)
            val files = response.optJSONArray("audio_files") ?: JSONArray()
            for (i in 0 until files.length()) {
                val item = files.getJSONObject(i)
                val key = item.optString("verse_key")
                val number = key.substringAfter(':', "").toIntOrNull()
                    ?: error("مفتاح آية غير صالح في Quran Foundation")
                val rawUrl = item.optString("url")
                val url = when {
                    rawUrl.startsWith("https://") || rawUrl.startsWith("http://") -> rawUrl
                    rawUrl.startsWith("//") -> "https:$rawUrl"
                    rawUrl.isNotBlank() -> "https://verses.quran.foundation/" + rawUrl.trimStart('/')
                    else -> error("رابط صوت آية فارغ في Quran Foundation")
                }
                segments += AudioSegment(number, url)
            }
            val pagination = response.optJSONObject("pagination")
            totalPages = pagination?.optInt("total_pages", page) ?: page
            page++
        } while (page <= totalPages)

        return SurahAudio(
            surahNumber,
            match.optString("reciter_name", requestedName),
            Provider.QURAN_FOUNDATION,
            segments
        )
    }

    private fun findMatchingRecitation(items: JSONArray, requestedName: String): JSONObject? {
        val wanted = normalizeName(requestedName)
        if (wanted.isBlank()) return null
        for (i in 0 until items.length()) {
            val item = items.getJSONObject(i)
            val names = listOf(
                item.optString("reciter_ar"),
                item.optString("reciter_name"),
                item.optString("name_ar"),
                item.optString("reciter_en")
            ).map(::normalizeName).filter { it.isNotBlank() }
            if (wanted in names) return item
        }
        return null
    }

    private fun normalizeName(value: String): String =
        value.lowercase(Locale.ROOT)
            .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
            .trim()
            .replace(Regex("\\s+"), " ")

    private fun validateAyahByAyah(audio: SurahAudio) {
        check(audio.surahNumber in 1..114) { "رقم السورة غير صالح" }
        val expectedCount = SURAH_AYAH_COUNTS[audio.surahNumber - 1]
        check(audio.segments.size == expectedCount) {
            "المصدر لم يُرجع كل آيات السورة كملفات مستقلة"
        }
        check(audio.segments.map { it.ayahNumber } == (1..expectedCount).toList()) {
            "ملفات الآيات ناقصة أو غير مرتبة"
        }
        check(audio.segments.all { it.url.startsWith("https://") }) {
            "توجد روابط صوت آيات غير آمنة أو غير صالحة"
        }
    }

    private fun qfGetJson(endpoint: String): JSONObject {
        val clientId = qfClientId ?: error("بيانات Quran Foundation غير مضبوطة")
        val token = qfAccessToken ?: error("رمز وصول Quran Foundation غير مضبوط")
        return getJson(endpoint) {
            setRequestProperty("x-client-id", clientId)
            setRequestProperty("x-auth-token", token)
        }
    }

    private fun getJson(endpoint: String, headers: HttpURLConnection.() -> Unit = {}): JSONObject {
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "Thbat-Quran-Android")
            headers()
        }
        try {
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.use { input ->
                BufferedReader(InputStreamReader(input, Charsets.UTF_8)).use { it.readText() }
            }.orEmpty()
            check(status in 200..299) { "HTTP $status: ${body.take(160)}" }
            return JSONObject(body)
        } finally {
            connection.disconnect()
        }
    }

    private val SURAH_AYAH_COUNTS = intArrayOf(
        7,286,200,176,120,165,206,75,129,109,123,111,43,52,99,128,111,110,98,135,
        112,78,118,64,77,227,93,88,69,60,34,30,73,54,45,83,182,88,75,85,
        54,53,89,59,37,35,38,29,18,45,60,49,62,55,78,96,29,22,24,13,
        14,11,11,18,12,12,30,52,52,44,28,28,20,56,40,31,50,40,46,42,
        29,19,36,25,22,17,19,26,30,20,15,21,11,8,8,19,5,8,8,11,
        11,8,3,9,5,4,7,3,6,3,5,4,5,6
    )
}
