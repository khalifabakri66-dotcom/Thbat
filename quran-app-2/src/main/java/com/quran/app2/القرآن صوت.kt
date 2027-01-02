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
 * مستودع الصوت القرآني.
 *
 * ترتيب المصادر:
 * 1) AlQuran Cloud: قائمة الإصدارات الصوتية ومقاطع الآيات.
 * 2) MP3Quran API: تسجيل كامل للسورة مع بيانات القارئ والتلاوة.
 * 3) Quran-API / EveryAyah: مصدر بديل لملفات السور لعدد من القراء.
 *
 * لا يفرض هذا الملف اختيار رواية، ولا ينزّل الملفات أو يحفظها محلياً.
 */
object QuranAudioRepository {
    private const val ALQURAN_BASE = "https://api.alquran.cloud/v1"
    private const val MP3QURAN_BASE = "https://api.mp3quran.net/v4"
    private const val QURAN_API_BASE = "https://quranapi.pages.dev/api"
    private const val CONNECT_TIMEOUT_MS = 12_000
    private const val READ_TIMEOUT_MS = 20_000

    enum class Provider { ALQURAN_CLOUD, MP3QURAN, QURAN_API }

    data class Reciter(
        val id: String,
        val name: String,
        val provider: Provider,
        val editionIdentifier: String? = null,
        val searchName: String? = null
    )

    data class AudioSegment(
        val ayahNumber: Int?,
        val url: String
    )

    data class SurahAudio(
        val surahNumber: Int,
        val reciterName: String,
        val provider: Provider,
        val segments: List<AudioSegment>
    ) {
        /** For providers returning one complete surah file. */
        val singleAudioUrl: String?
            get() = segments.singleOrNull()?.url
    }

    /**
     * Loads the reciter catalogue from AlQuran Cloud first.
     * If unavailable, it tries MP3Quran and then Quran-API / EveryAyah.
     */
    suspend fun getReciters(): List<Reciter> = withContext(Dispatchers.IO) {
        val errors = mutableListOf<String>()
        val loaders = listOf<() -> List<Reciter>>(
            { loadAlQuranCloudReciters() },
            { loadMp3QuranReciters() },
            { loadQuranApiReciters() }
        )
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
     * Tries the selected reciter on its own provider first.
     * If it fails, resolves the same reciter by name on each independent backup.
     * A different reciter is never substituted silently.
     */
    suspend fun getSurahAudio(surahNumber: Int, reciter: Reciter): SurahAudio =
        withContext(Dispatchers.IO) {
            require(surahNumber in 1..114) { "رقم السورة يجب أن يكون بين 1 و114" }
            val errors = mutableListOf<String>()

            val attempts = listOf<() -> SurahAudio>(
                { fetchFromAlQuranCloud(surahNumber, reciter) },
                { fetchFromMp3Quran(surahNumber, reciter.searchName ?: reciter.name) },
                { fetchFromQuranApi(surahNumber, reciter.searchName ?: reciter.name) }
            )
            for (attempt in attempts) {
                try {
                    val audio = attempt()
                    validateAudio(audio)
                    return@withContext audio
                } catch (error: Exception) {
                    errors += (error.message ?: "تعذّر الحصول على التسجيل")
                }
            }
            throw IllegalStateException(
                "لم نعثر على تسجيل متاح لهذا القارئ في المصادر الثلاثة. " +
                    errors.joinToString(" | ")
            )
        }

    private fun loadAlQuranCloudReciters(): List<Reciter> {
        val root = getJson("$ALQURAN_BASE/edition/format/audio")
        check(root.optString("code") == "200") { "AlQuran Cloud لم يُرجع قائمة ناجحة" }
        val data = root.getJSONArray("data")
        return buildList {
            for (i in 0 until data.length()) {
                val item = data.getJSONObject(i)
                val identifier = item.optString("identifier")
                if (identifier.isNotBlank()) {
                    add(
                        Reciter(
                            id = identifier,
                            name = item.optString("name").ifBlank {
                                item.optString("englishName", identifier)
                            },
                            provider = Provider.ALQURAN_CLOUD,
                            editionIdentifier = identifier,
                            searchName = item.optString("englishName").ifBlank { item.optString("name") }
                        )
                    )
                }
            }
        }
    }

    private fun fetchFromAlQuranCloud(surahNumber: Int, reciter: Reciter): SurahAudio {
        val edition = reciter.editionIdentifier
            ?: error("هذا القارئ ليس إصداراً من AlQuran Cloud")
        val root = getJson("$ALQURAN_BASE/surah/$surahNumber/$edition")
        check(root.optString("code") == "200") { "تعذّر جلب صوت السورة من AlQuran Cloud" }
        val ayahs = root.getJSONObject("data").getJSONArray("ayahs")
        val segments = buildList {
            for (i in 0 until ayahs.length()) {
                val ayah = ayahs.getJSONObject(i)
                val audioUrl = ayah.optString("audio")
                if (audioUrl.startsWith("https://") || audioUrl.startsWith("http://")) {
                    add(AudioSegment(ayah.optInt("numberInSurah"), audioUrl))
                }
            }
        }
        return SurahAudio(surahNumber, reciter.name, Provider.ALQURAN_CLOUD, segments)
    }

    private fun loadMp3QuranReciters(): List<Reciter> {
        val root = getJson("$MP3QURAN_BASE/reciters")
        val data = root.optJSONArray("data") ?: JSONArray()
        return buildList {
            for (i in 0 until data.length()) {
                val item = data.getJSONObject(i)
                val slug = item.optString("slug")
                if (slug.isNotBlank()) {
                    add(
                        Reciter(
                            id = slug,
                            name = item.optString("name", slug),
                            provider = Provider.MP3QURAN
                        )
                    )
                }
            }
        }
    }

    private fun fetchFromMp3Quran(surahNumber: Int, requestedName: String): SurahAudio {
        val search = encode(requestedName)
        val recitersRoot = getJson("$MP3QURAN_BASE/reciters?q=$search")
        val reciters = recitersRoot.optJSONArray("data") ?: JSONArray()
        val matchedReciter = findMatchingName(reciters, requestedName)
            ?: error("لم يُعثر على القارئ نفسه في MP3Quran")
        val slug = matchedReciter.optString("slug")
        check(slug.isNotBlank()) { "معرّف القارئ غير متاح في MP3Quran" }

        val recitationsRoot = getJson("$MP3QURAN_BASE/recitations?reciter=${encode(slug)}")
        val recitations = recitationsRoot.optJSONArray("data") ?: JSONArray()
        check(recitations.length() > 0) { "لا توجد تلاوة متاحة لهذا القارئ في MP3Quran" }
        val code = recitations.getJSONObject(0).optString("code")
        check(code.isNotBlank()) { "رمز التلاوة غير متاح في MP3Quran" }

        val audioRoot = getJson("$MP3QURAN_BASE/recitations/$code/surahs/$surahNumber")
        val data = audioRoot.getJSONObject("data")
        val url = data.getJSONObject("files").getJSONObject("original").optString("url")
        check(url.startsWith("https://")) { "رابط الصوت غير صالح في MP3Quran" }
        return SurahAudio(
            surahNumber, matchedReciter.optString("name", requestedName),
            Provider.MP3QURAN, listOf(AudioSegment(null, url))
        )
    }

    /**
     * Quran-API publishes the surah audio catalogue and exposes the original
     * EveryAyah URL as well as a hosted mirror URL. This provider is independent
     * of AlQuran Cloud and MP3Quran.
     */
    private fun loadQuranApiReciters(): List<Reciter> {
        val root = getJson("$QURAN_API_BASE/audio/1.json")
        return buildList {
            val keys = root.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val item = root.optJSONObject(key) ?: continue
                val name = item.optString("reciter")
                if (name.isNotBlank()) {
                    add(
                        Reciter(
                            id = key,
                            name = name,
                            provider = Provider.QURAN_API
                        )
                    )
                }
            }
        }
    }

    private fun fetchFromQuranApi(surahNumber: Int, requestedName: String): SurahAudio {
        val root = getJson("$QURAN_API_BASE/audio/$surahNumber.json")
        var matched: JSONObject? = null
        var matchedScore = 0
        val keys = root.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val item = root.optJSONObject(key) ?: continue
            val candidate = normalizeName(item.optString("reciter"))
            val wanted = normalizeName(requestedName)
            val score = when {
                candidate.isBlank() || wanted.isBlank() -> 0
                candidate == wanted -> 100
                candidate.contains(wanted) || wanted.contains(candidate) -> 80
                else -> 0
            }
            if (score > matchedScore) {
                matched = item
                matchedScore = score
            }
        }
        val audio = matched ?: error("لم يُعثر على القارئ نفسه في Quran-API / EveryAyah")
        val url = audio.optString("originalUrl").ifBlank { audio.optString("url") }
        check(url.startsWith("https://") || url.startsWith("http://")) {
            "رابط التسجيل غير صالح في Quran-API / EveryAyah"
        }
        return SurahAudio(
            surahNumber, audio.optString("reciter", requestedName),
            Provider.QURAN_API, listOf(AudioSegment(null, url))
        )
    }

    private fun findMatchingName(items: JSONArray, requestedName: String): JSONObject? {
        val wanted = normalizeName(requestedName)
        if (wanted.isBlank()) return null
        var best: JSONObject? = null
        var bestScore = 0
        for (i in 0 until items.length()) {
            val item = items.getJSONObject(i)
            val candidate = normalizeName(item.optString("name"))
            if (candidate.isBlank()) continue
            val score = when {
                candidate == wanted -> 100
                candidate.contains(wanted) || wanted.contains(candidate) -> 80
                else -> {
                    val wantedTokens = wanted.split(' ').filter { it.length > 2 }.toSet()
                    val candidateTokens = candidate.split(' ').filter { it.length > 2 }.toSet()
                    if (wantedTokens.isEmpty()) 0
                    else (wantedTokens.intersect(candidateTokens).size * 100) / wantedTokens.size
                }
            }
            if (score > bestScore) {
                bestScore = score
                best = item
            }
        }
        return best?.takeIf { bestScore >= 80 }
    }

    private fun normalizeName(value: String): String =
        value.lowercase(Locale.ROOT)
            .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
            .trim()
            .replace(Regex("\\s+"), " ")

    private fun validateAudio(audio: SurahAudio) {
        check(audio.surahNumber in 1..114) { "رقم السورة غير صالح" }
        check(audio.segments.isNotEmpty()) { "المصدر لم يُرجع أي ملف صوتي" }
        check(audio.segments.all {
            it.url.startsWith("https://") || it.url.startsWith("http://")
        }) { "توجد روابط صوت غير صالحة" }
        val ayahNumbers = audio.segments.mapNotNull { it.ayahNumber }
        if (ayahNumbers.isNotEmpty()) {
            check(ayahNumbers == (1..ayahNumbers.size).toList()) {
                "مقاطع الآيات غير مكتملة أو غير متسلسلة"
            }
        }
    }

    private fun encode(value: String): String =
        URLEncoder.encode(value, Charsets.UTF_8.name())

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
