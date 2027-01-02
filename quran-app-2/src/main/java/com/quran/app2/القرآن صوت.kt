package com.quran.app2

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/**
 * صوت القرآن بملف واحد كامل لكل سورة (وليس مقطعاً مستقلاً لكل آية).
 *
 * ترتيب المصادر:
 * 1) AlQuran Cloud CDN: قائمة القراء الأساسية وروابط السور الكاملة.
 * 2) Quran Foundation: chapter_recitations، ملف كامل للسورة.
 * 3) MP3Quran API: ملف السورة الكامل من moshaf المطابق للقارئ.
 *
 * لا يتم استبدال القارئ بقارئ آخر عند الانتقال إلى مصدر احتياطي.
 */
object QuranAudioRepository {
    private const val ALQURAN_API = "https://api.alquran.cloud/v1"
    private const val ALQURAN_SURAH_CDN = "https://cdn.islamic.network/quran/audio-surah/128"
    private const val QF_API = "https://api.quran.com/api/v4"
    private const val MP3QURAN_API = "https://mp3quran.net/api/v3"
    private const val CONNECT_TIMEOUT_MS = 12_000
    private const val READ_TIMEOUT_MS = 20_000

    enum class Provider { ALQURAN_CLOUD, QURAN_FOUNDATION, MP3QURAN }

    /** القارئ كما يظهر في قائمة AlQuran Cloud، مع معرّف الإصدار الأصلي. */
    data class Reciter(
        val id: String,
        val name: String,
        val provider: Provider = Provider.ALQURAN_CLOUD,
        val editionIdentifier: String = id,
        val englishName: String = ""
    )

    /** رابط ملف MP3 واحد يحتوي السورة كاملة. */
    data class SurahAudio(
        val surahNumber: Int,
        val reciter: Reciter,
        val provider: Provider,
        val url: String,
        val durationMs: Long? = null,
        val fileSizeBytes: Long? = null
    )

    /**
     * قائمة القراء مصدرها AlQuran Cloud حصراً، وبالترتيب الذي يعيده الموقع.
     * لا نخلط قوائم القراء من مزودي الاحتياط حتى لا تتغير هوية القائمة الأساسية.
     */
    suspend fun getReciters(): List<Reciter> = withContext(Dispatchers.IO) {
        val root = getJson("$ALQURAN_API/edition/format/audio")
        check(root.optString("code") == "200") { "تعذّر تحميل قائمة قراء AlQuran Cloud" }
        val data = root.getJSONArray("data")
        buildList {
            for (index in 0 until data.length()) {
                val item = data.getJSONObject(index)
                val identifier = item.optString("identifier").trim()
                if (identifier.isNotEmpty()) {
                    val arabicName = item.optString("name").trim()
                    val englishName = item.optString("englishName").trim()
                    add(
                        Reciter(
                            id = identifier,
                            name = arabicName.ifBlank { englishName.ifBlank { identifier } },
                            editionIdentifier = identifier,
                            englishName = englishName
                        )
                    )
                }
            }
        }
    }

    /**
     * يبحث عن تسجيل كامل للسورة للقارئ المحدد، ويجرب المصادر بالترتيب.
     * لا يقبل روابط الآيات المنفصلة ولا يبدل اسم القارئ.
     */
    suspend fun getSurahAudio(surahNumber: Int, reciter: Reciter): SurahAudio =
        withContext(Dispatchers.IO) {
            require(surahNumber in 1..114) { "رقم السورة يجب أن يكون بين 1 و114" }
            val failures = mutableListOf<String>()

            val providers = listOf<Pair<Provider, () -> SurahAudio>>(
                Provider.ALQURAN_CLOUD to { fromAlQuranCloud(surahNumber, reciter) },
                Provider.QURAN_FOUNDATION to { fromQuranFoundation(surahNumber, reciter) },
                Provider.MP3QURAN to { fromMp3Quran(surahNumber, reciter) }
            )

            for ((provider, load) in providers) {
                try {
                    val audio = load()
                    check(audio.surahNumber == surahNumber) { "رقم السورة في نتيجة المصدر غير مطابق" }
                    check(audio.url.startsWith("https://")) { "المصدر أعاد رابطاً غير آمن" }
                    return@withContext audio
                } catch (error: Exception) {
                    failures += "$provider: ${error.message ?: "تعذّر جلب الملف"}"
                }
            }

            throw IllegalStateException(
                "لا يتوفر ملف كامل لهذه السورة للقارئ ${reciter.name} في المصادر الثلاثة. " +
                    failures.joinToString(" | ")
            )
        }

    /** AlQuran Cloud يفصل بين API الآيات وCDN السور الكاملة. */
    private fun fromAlQuranCloud(surahNumber: Int, reciter: Reciter): SurahAudio {
        val edition = reciter.editionIdentifier
        check(edition.isNotBlank()) { "معرّف إصدار القارئ غير متاح" }
        val url = "$ALQURAN_SURAH_CDN/$edition/$surahNumber.mp3"
        check(isReachable(url)) { "ملف السورة غير متاح لهذا الإصدار على CDN" }
        return SurahAudio(surahNumber, reciter, Provider.ALQURAN_CLOUD, url)
    }

    /** Quran Foundation يوفّر endpoint مخصصاً لملف الفصل/السورة كاملاً. */
    private fun fromQuranFoundation(surahNumber: Int, reciter: Reciter): SurahAudio {
        val root = getJson("$QF_API/resources/chapter_reciters?language=ar")
        val items = root.optJSONArray("chapter_reciters")
            ?: root.optJSONArray("reciters")
            ?: root.optJSONArray("data")
            ?: JSONArray()
        val match = findExactReciter(items, reciter)
            ?: error("القارئ نفسه غير موجود في قائمة Quran Foundation")
        val reciterId = match.optInt("id", -1)
        check(reciterId > 0) { "معرّف قارئ Quran Foundation غير صالح" }

        val response = getJson("$QF_API/chapter_recitations/$reciterId/$surahNumber")
        val audio = response.optJSONObject("audio_file")
            ?: response.optJSONObject("audioFile")
            ?: error("لم يرجع Quran Foundation ملفاً كاملاً للسورة")
        val url = audio.optString("audio_url").ifBlank { audio.optString("url") }
        check(url.startsWith("https://") || url.startsWith("http://")) {
            "رابط ملف السورة غير موجود في استجابة Quran Foundation"
        }
        return SurahAudio(
            surahNumber = surahNumber,
            reciter = reciter,
            provider = Provider.QURAN_FOUNDATION,
            url = if (url.startsWith("//")) "https:$url" else url,
            durationMs = audio.optLong("duration", -1).takeIf { it > 0 },
            fileSizeBytes = audio.optLong("file_size", -1).takeIf { it > 0 }
        )
    }

    /**
     * MP3Quran v3 يعيد المصاحف/الروايات لكل قارئ مع مجلد الصوت،
     * واسم ملف السورة يكون رقمها بثلاث خانات ثم mp3.
     */
    private fun fromMp3Quran(surahNumber: Int, reciter: Reciter): SurahAudio {
        val root = getJson("$MP3QURAN_API/reciters?language=eng")
        val reciters = root.optJSONArray("reciters") ?: JSONArray()
        val match = findExactReciter(reciters, reciter)
            ?: error("القارئ نفسه غير موجود في MP3Quran")
        val moshafList = match.optJSONArray("moshaf") ?: JSONArray()
        val candidates = mutableListOf<String>()

        for (index in 0 until moshafList.length()) {
            val moshaf = moshafList.getJSONObject(index)
            val server = moshaf.optString("server").trim()
            if (!server.startsWith("https://")) continue

            val surahList = moshaf.optString("surah_list")
            val hasSurah = surahList.isBlank() ||
                surahList.split(",").mapNotNull { it.trim().toIntOrNull() }.contains(surahNumber)
            if (hasSurah) candidates += server.trimEnd('/') + "/" +
                surahNumber.toString().padStart(3, '0') + ".mp3"
        }

        val url = candidates.firstOrNull { isReachable(it) }
            ?: error("لا يوجد ملف كامل لهذه السورة في مصاحف القارئ على MP3Quran")
        return SurahAudio(surahNumber, reciter, Provider.MP3QURAN, url)
    }

    /** مطابقة الاسم فقط؛ لا نستخدم رقم قارئ من موقع لتمثيل قارئ آخر. */
    private fun findExactReciter(items: JSONArray, requested: Reciter): JSONObject? {
        val acceptedNames = setOf(
            normalizeName(requested.name),
            normalizeName(requested.englishName)
        ).filter { it.isNotBlank() }.toSet()
        if (acceptedNames.isEmpty()) return null

        for (index in 0 until items.length()) {
            val item = items.optJSONObject(index) ?: continue
            val names = listOf(
                item.optString("name"),
                item.optString("reciter_name"),
                item.optString("englishName"),
                item.optString("english_name")
            ).map(::normalizeName)
            if (names.any { it.isNotBlank() && it in acceptedNames }) return item
        }
        return null
    }

    private fun normalizeName(value: String): String =
        value.lowercase(Locale.ROOT)
            .replace(Regex("[\\u064B-\\u065F\\u0670]"), "")
            .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
            .trim()
            .replace(Regex("\\s+"), " ")

    /** فحص وجود الملف قبل اعتماد رابط المصدر، مع اتباع تحويلات CDN. */
    private fun isReachable(url: String): Boolean {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "HEAD"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Thbat-Quran-Android")
        }
        return try {
            connection.responseCode in 200..299
        } finally {
            connection.disconnect()
        }
    }

    private fun getJson(endpoint: String): JSONObject {
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "Thbat-Quran-Android")
        }
        try {
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.use { input ->
                BufferedReader(InputStreamReader(input, Charsets.UTF_8)).use { it.readText() }
            }.orEmpty()
            check(status in 200..299) { "HTTP $status من $endpoint: ${body.take(140)}" }
            return JSONObject(body)
        } finally {
            connection.disconnect()
        }
    }
}
