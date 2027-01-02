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
 * مستودع الصوت القرآني، وجميع المصادر هنا تعمل بمقاطع مستقلة آيةً بآية.
 *
 * 1) AlQuran Cloud: المصدر الأساسي، ويرجع رابطاً مستقلاً لكل آية.
 * 2) Quran Foundation: مصدر احتياطي، واجهة ayah-by-ayah recitations.
 * 3) Quran API (The Quran Project): مصدر احتياطي ثانٍ، طلب مستقل لكل آية.
 *
 * لا تُقبل ملفات السورة المجمّعة، ولا يُستبدل القارئ المختار بقارئ آخر بصمت.
 */
object QuranAudioRepository {
    private const val ALQURAN_BASE = "https://api.alquran.cloud/v1"
    private const val QF_BASE = "https://api.quran.com/api/v4"
    private const val VERSE_AUDIO_API = "https://quranapi.pages.dev/api"
    private const val CONNECT_TIMEOUT_MS = 12_000
    private const val READ_TIMEOUT_MS = 20_000

    enum class Provider { ALQURAN_CLOUD, QURAN_FOUNDATION, QURAN_API }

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

    private val surahAyahCounts = intArrayOf(
        7, 286, 200, 176, 120, 165, 206, 75, 129, 109, 123, 111, 43, 52,
        99, 128, 111, 110, 98, 135, 112, 78, 118, 64, 77, 227, 93, 88,
        69, 60, 34, 30, 73, 54, 45, 83, 182, 88, 75, 85, 54, 53, 89,
        59, 37, 35, 38, 29, 18, 45, 60, 49, 62, 55, 78, 96, 29, 22,
        24, 13, 14, 11, 11, 18, 12, 12, 30, 52, 52, 44, 28, 28, 20,
        56, 40, 31, 50, 40, 46, 42, 29, 19, 36, 25, 22, 17, 19, 26,
        30, 20, 15, 21, 11, 8, 8, 19, 5, 8, 8, 11, 11, 8, 3, 9,
        5, 4, 7, 3, 6, 3, 5, 4, 5, 6
    )

    suspend fun getReciters(): List<Reciter> = withContext(Dispatchers.IO) {
        val errors = mutableListOf<String>()
        val loaders = listOf<() -> List<Reciter>>(
            { loadAlQuranCloudReciters() },
            { loadQuranFoundationReciters() },
            { loadQuranApiReciters() }
        )
        for (loader in loaders) {
            try {
                val list = loader()
                if (list.isNotEmpty()) return@withContext list
            } catch (error: Exception) {
                errors += (error.message ?: "تعذّر تحميل قائمة القراء")
            }
        }
        throw IllegalStateException("تعذّر تحميل قائمة القراء: ${errors.joinToString(" | ")}")
    }

    /**
     * يرجع مقطعاً مستقلاً لكل آية وبالترتيب من 1 إلى عدد آيات السورة.
     * إذا فشل المصدر الأساسي، يُجرّب المصدران الاحتياطيان للقارئ نفسه.
     */
    suspend fun getSurahAudio(surahNumber: Int, reciter: Reciter): SurahAudio =
        withContext(Dispatchers.IO) {
            require(surahNumber in 1..114) { "رقم السورة يجب أن يكون بين 1 و114" }
            val attempts = listOf<() -> SurahAudio>(
                { fetchFromAlQuranCloud(surahNumber, reciter) },
                { fetchFromQuranFoundation(surahNumber, reciter.name) },
                { fetchFromQuranApi(surahNumber, reciter.name) }
            )
            val errors = mutableListOf<String>()
            for (attempt in attempts) {
                try {
                    val audio = attempt()
                    validateAyahByAyah(audio, surahNumber)
                    return@withContext audio
                } catch (error: Exception) {
                    errors += (error.message ?: "تعذّر الحصول على مقاطع الآيات")
                }
            }
            throw IllegalStateException(
                "لم نعثر على مقاطع آية بآية لهذا القارئ في المصادر الثلاثة. " +
                    errors.joinToString(" | ")
            )
        }

    private fun loadAlQuranCloudReciters(): List<Reciter> {
        val root = getJson("$ALQURAN_BASE/edition/format/audio")
        check(root.optString("code") == "200") { "تعذّر تحميل قراء AlQuran Cloud" }
        val data = root.getJSONArray("data")
        return buildList {
            for (i in 0 until data.length()) {
                val item = data.getJSONObject(i)
                val identifier = item.optString("identifier")
                if (identifier.isNotBlank()) {
                    add(
                        Reciter(
                            identifier,
                            item.optString("name").ifBlank {
                                item.optString("englishName", identifier)
                            },
                            Provider.ALQURAN_CLOUD,
                            identifier
                        )
                    )
                }
            }
        }
    }

    private fun fetchFromAlQuranCloud(surahNumber: Int, reciter: Reciter): SurahAudio {
        val edition = reciter.editionIdentifier
            ?: error("معرّف إصدار القارئ غير متاح في AlQuran Cloud")
        val root = getJson("$ALQURAN_BASE/surah/$surahNumber/$edition")
        check(root.optString("code") == "200") { "تعذّر جلب السورة من AlQuran Cloud" }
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

    private fun loadQuranFoundationReciters(): List<Reciter> {
        val root = getJson("$QF_BASE/resources/recitations?language=ar")
        val data = root.optJSONArray("recitations") ?: JSONArray()
        return buildList {
            for (i in 0 until data.length()) {
                val item = data.getJSONObject(i)
                val id = item.optInt("id", -1)
                val name = item.optString("reciter_name")
                if (id > 0 && name.isNotBlank()) {
                    add(Reciter(id.toString(), name, Provider.QURAN_FOUNDATION))
                }
            }
        }
    }

    private fun fetchFromQuranFoundation(
        surahNumber: Int,
        requestedName: String
    ): SurahAudio {
        val recitersRoot = getJson("$QF_BASE/resources/recitations?language=ar")
        val reciters = recitersRoot.optJSONArray("recitations") ?: JSONArray()
        val reciter = findMatchingName(reciters, requestedName, "reciter_name")
            ?: error("القارئ نفسه غير متاح في Quran Foundation")
        val recitationId = reciter.optInt("id", -1)
        check(recitationId > 0) { "معرّف التلاوة غير صالح في Quran Foundation" }

        val root = getJson(
            "$QF_BASE/recitations/$recitationId?chapter_number=$surahNumber"
        )
        val audioFiles = root.getJSONObject("audio_files").getJSONArray("audio_files")
        val segments = buildList {
            for (i in 0 until audioFiles.length()) {
                val item = audioFiles.getJSONObject(i)
                val verseKey = item.optString("verse_key")
                val verseSurah = verseKey.substringBefore(':').toIntOrNull()
                val verseNumber = verseKey.substringAfter(':').toIntOrNull()
                if (verseSurah == surahNumber && verseNumber != null) {
                    val rawUrl = item.optString("url")
                    val resolvedUrl = when {
                        rawUrl.startsWith("https://") || rawUrl.startsWith("http://") -> rawUrl
                        rawUrl.startsWith("//") -> "https:$rawUrl"
                        rawUrl.isNotBlank() -> "https://verses.quran.foundation/$rawUrl"
                        else -> ""
                    }
                    if (resolvedUrl.startsWith("https://")) {
                        add(AudioSegment(verseNumber, resolvedUrl))
                    }
                }
            }
        }
        return SurahAudio(
            surahNumber, reciter.optString("reciter_name", requestedName),
            Provider.QURAN_FOUNDATION, segments
        )
    }

    private fun loadQuranApiReciters(): List<Reciter> = listOf(
        Reciter("1", "Mishary Rashid Al Afasy", Provider.QURAN_API),
        Reciter("2", "Abu Bakr Al Shatri", Provider.QURAN_API),
        Reciter("3", "Nasser Al Qatami", Provider.QURAN_API),
        Reciter("4", "Yasser Al Dosari", Provider.QURAN_API),
        Reciter("5", "Hani Ar Rifai", Provider.QURAN_API)
    )

    /**
     * The Quran Project API returns a separate audio URL for the requested ayah.
     * We request every ayah independently; no full-surah file is accepted.
     */
    private fun fetchFromQuranApi(
        surahNumber: Int,
        requestedName: String
    ): SurahAudio {
        val reciterId = when (normalizeName(requestedName)) {
            normalizeName("Mishary Rashid Al Afasy"),
            normalizeName("مشاري بن راشد العفاسي") -> "1"
            normalizeName("Abu Bakr Al Shatri"),
            normalizeName("أبو بكر الشاطري") -> "2"
            normalizeName("Nasser Al Qatami"),
            normalizeName("ناصر القطامي") -> "3"
            normalizeName("Yasser Al Dosari"),
            normalizeName("ياسر الدوسري") -> "4"
            normalizeName("Hani Ar Rifai"),
            normalizeName("هاني الرفاعي") -> "5"
            else -> error("هذا القارئ غير متاح في Quran API")
        }
        val count = surahAyahCounts[surahNumber - 1]
        val segments = buildList {
            for (ayahNumber in 1..count) {
                val root = getJson("$VERSE_AUDIO_API/audio/$surahNumber/$ayahNumber.json")
                val item = root.optJSONObject(reciterId)
                    ?: error("لا يوجد تسجيل للقارئ للآية $ayahNumber")
                val url = item.optString("url")
                check(url.startsWith("https://")) {
                    "رابط صوت الآية $ayahNumber غير صالح"
                }
                add(AudioSegment(ayahNumber, url))
            }
        }
        return SurahAudio(surahNumber, requestedName, Provider.QURAN_API, segments)
    }

    private fun findMatchingName(
        items: JSONArray,
        requestedName: String,
        nameField: String
    ): JSONObject? {
        val wanted = normalizeName(requestedName)
        if (wanted.isBlank()) return null
        for (i in 0 until items.length()) {
            val item = items.getJSONObject(i)
            if (normalizeName(item.optString(nameField)) == wanted) return item
        }
        return null
    }

    private fun normalizeName(value: String): String =
        value.lowercase(Locale.ROOT)
            .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
            .trim()
            .replace(Regex("\\s+"), " ")

    private fun validateAyahByAyah(audio: SurahAudio, surahNumber: Int) {
        check(audio.surahNumber == surahNumber) { "رقم السورة في الاستجابة غير مطابق" }
        val expectedCount = surahAyahCounts[surahNumber - 1]
        check(audio.segments.size == expectedCount) {
            "المصدر لم يُرجع جميع آيات السورة: وصل ${audio.segments.size} من $expectedCount"
        }
        check(audio.segments.map { it.ayahNumber } == (1..expectedCount).toList()) {
            "مقاطع الصوت ليست آية بآية أو ترتيب الآيات غير مكتمل"
        }
        check(audio.segments.all { it.url.startsWith("https://") }) {
            "توجد روابط صوتية غير صالحة"
        }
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
            check(status in 200..299) { "HTTP $status: ${body.take(160)}" }
            return JSONObject(body)
        } finally {
            connection.disconnect()
        }
    }
}
