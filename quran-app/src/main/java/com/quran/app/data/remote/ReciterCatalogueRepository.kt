package com.quran.app.data.remote

import com.quran.app.domain.model.VerifiedAudioTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Hafs is imported from AlQuran Cloud. The other five riwayat are imported
 * from Quranpedia. Only recordings with verified coverage of surahs 1..114
 * are returned to the selectable catalogue.
 */
class ReciterCatalogueRepository(
    private val cloud: AlQuranCloudRecitersRepository = AlQuranCloudRecitersRepository(),
    private val quranpediaBaseUrl: String = "https://api.quranpedia.net"
) {
    private val catalogueMutex = Mutex()
    private val catalogueCache = mutableMapOf<String, Pair<Long, List<AudioReciterEdition>>>()

    suspend fun getCompleteEditions(riwayaId: String): List<AudioReciterEdition> {
        catalogueMutex.lock()
        try {
            val cached = catalogueCache[riwayaId]
            if (cached != null && System.currentTimeMillis() - cached.first < CACHE_TTL_MS) {
                return cached.second
            }
            val loaded = when (riwayaId) {
                "hafs" -> getCompleteHafsEditions()
                "shuba", "warsh", "qaloon", "duri_abu_amr", "susi" ->
                    getCompleteQuranpediaEditions(riwayaId)
                else -> emptyList()
            }
            catalogueCache[riwayaId] = System.currentTimeMillis() to loaded
            return loaded
        } finally {
            catalogueMutex.unlock()
        }
    }

    /**
     * Builds one verified playlist for the chosen edition and surah.
     * Quranpedia's single surah file is split into timed ayah clips; AlQuran
     * Cloud supplies one audio URL per ayah.
     */
    suspend fun getVerifiedSurahTracks(
        riwayaId: String,
        selectedEditionId: String,
        surahNumber: Int,
        expectedAyahs: List<ExpectedAyah>
    ): List<VerifiedAudioTrack> = withContext(Dispatchers.IO) {
        require(surahNumber in 1..114 && expectedAyahs.isNotEmpty())
        require(expectedAyahs.map { it.verseNumber } == (1..expectedAyahs.size).toList())
        when (riwayaId) {
            "hafs" -> {
                val normalizedId = when (selectedEditionId) {
                    "husary" -> "ar.husary"
                    "minshawi" -> "ar.minshawi"
                    "abdulbasit" -> "ar.abdulbasit"
                    "afasy" -> "ar.alafasy"
                    "muaiqly" -> "ar.mahermuaiqly"
                    "sudais" -> "ar.sudais"
                    else -> selectedEditionId
                }
                val edition = getCompleteEditions("hafs")
                    .firstOrNull { it.identifier == normalizedId }
                    ?: error("الإصدار المختار غير موجود في فهرس AlQuran Cloud")
                require(edition.type == "versebyverse") {
                    "الإصدار لا يحتوي تسجيلات قرآنية آيةً بآية"
                }
                val candidates = AlQuranCloudAudioRepository().getSurahAudioCandidates(
                    surahNumber = surahNumber,
                    expectedAyahs = expectedAyahs,
                    editionId = edition.identifier
                )
                require(candidates.size == expectedAyahs.size)
                candidates.map { candidate ->
                    VerifiedAudioTrack(
                        surahNumber = candidate.surahNumber,
                        verseNumber = candidate.verseNumber,
                        globalAyahNumber = candidate.globalAyahNumber,
                        audioUrl = candidate.audioUrl,
                        reciterId = edition.identifier,
                        reciterName = edition.displayName,
                        riwayaId = "hafs",
                        riwayaEvidenceReference = "https://api.alquran.cloud/v1/edition?format=audio&language=ar (Hafs is the app's designated AlQuran Cloud source; the provider does not publish a riwaya field)",
                        licenceEvidenceReference = "https://alquran.cloud/terms-and-conditions",
                        sourceId = "AlQuran Cloud"
                    )
                }
            }
            "warsh", "qaloon", "shuba", "duri_abu_amr", "susi" -> {
                val recitationId = selectedEditionId.removePrefix("quranpedia:").toIntOrNull()
                    ?: error("معرّف تلاوة Quranpedia غير صالح")
                val apiRiwaya = when (riwayaId) {
                    "qaloon" -> "qalun"
                    "shuba" -> "shubah"
                    "duri_abu_amr" -> "duri_an_abu_amr"
                    else -> riwayaId
                }
                val root = requestJson(
                    "$quranpediaBaseUrl/v2/recitations/$recitationId/surahs/$surahNumber"
                ) ?: error("تعذر تحميل تسجيل السورة من Quranpedia")
                val data = root.optJSONObject("data") ?: error("ملف السورة غير موجود")
                val recitation = root.optJSONObject("meta")?.optJSONObject("recitation")
                    ?: error("بيانات الرواية غير متاحة مع التسجيل")
                require(recitation.optString("riwayah") == apiRiwaya) {
                    "التسجيل لا يطابق الرواية المختارة"
                }
                val expectedMushafId = expectedAyahs.first().let { it.mushafId }
                    ?: error("هوية مصحف النص غير متاحة")
                require(recitation.optInt("mushaf_id", -1) == expectedMushafId) {
                    "ترقيم التسجيل لا يطابق مصحف الرواية المعروض"
                }
                val audioUrl = data.optString("url")
                require(audioUrl.startsWith("https://")) { "رابط التسجيل غير آمن" }
                val timings = data.optJSONArray("ayahs")
                    ?: error("توقيت الآيات غير متاح لهذا التسجيل")
                require(timings.length() >= expectedAyahs.size) {
                    "توقيتات التسجيل لا تغطي جميع آيات الرواية"
                }
                var previousVerse = 0
                val timedTracks = buildList(timings.length()) {
                    for (index in 0 until timings.length()) {
                        val timing = timings.getJSONObject(index)
                        val key = timing.optString("key")
                        val keySurah = key.substringBefore(":").toIntOrNull()
                        val verseNumber = key.substringAfter(":", "").toIntOrNull() ?: -1
                        require(keySurah == surahNumber && verseNumber in 1..expectedAyahs.size &&
                            verseNumber >= previousVerse) {
                            "ترتيب توقيت الآيات لا يطابق نص الرواية"
                        }
                        previousVerse = verseNumber
                        val expected = expectedAyahs[verseNumber - 1]
                        val start = timing.optLong("start_ms", -1L)
                        val end = timing.optLong("end_ms", -1L)
                        require(start >= 0L && end > start) { "توقيت آية غير صالح" }
                        add(
                            VerifiedAudioTrack(
                                surahNumber = surahNumber,
                                verseNumber = expected.verseNumber,
                                globalAyahNumber = expected.globalNumber,
                                audioUrl = audioUrl,
                                reciterId = "quranpedia:$recitationId",
                                reciterName = recitation.optString("reciter_ar")
                                    .ifBlank { recitation.optString("reciter_en") },
                                riwayaId = riwayaId,
                                riwayaEvidenceReference = "$quranpediaBaseUrl/v2/recitations?riwayah=$apiRiwaya",
                                licenceEvidenceReference = "https://quranpedia.net/api-docs (API usage policy; audio remains hosted by the provider)",
                                sourceId = "Quranpedia",
                                clipStartMs = start,
                                clipEndMs = end
                            )
                        )
                    }
                }
                require(timedTracks.map { it.verseNumber }.distinct().sorted() ==
                    (1..expectedAyahs.size).toList()) {
                    "التسجيل لا يحتوي توقيتاً لكل آيات السورة"
                }
                timedTracks
            }
            else -> error("الرواية المختارة غير مدعومة")
        }
    }

    private suspend fun getCompleteHafsEditions(): List<AudioReciterEdition> = coroutineScope {
        val editions = cloud.getArabicAudioEditions().filter { it.type == "versebyverse" }
        val gate = Semaphore(8)
        editions.map { edition ->
            async(Dispatchers.IO) { gate.withPermit { inspectCloudEdition(edition) } }
        }.awaitAll().filterNotNull()
    }

    /**
     * AlQuran Cloud does not publish surah coverage metadata. Verify all 114
     * surah responses and retain the per-ayah recording URLs.
     */
    private fun inspectCloudEdition(edition: AudioReciterEdition): AudioReciterEdition? {
        val expectedAyahCounts = intArrayOf(
            7,286,200,176,120,165,206,75,129,109,123,111,43,52,99,128,111,110,98,135,
            112,78,118,64,77,227,93,88,69,60,34,30,73,54,45,83,182,88,75,85,54,53,
            89,59,37,35,38,29,18,45,60,49,62,55,78,96,29,22,24,13,14,11,11,18,12,
            12,30,52,52,44,28,28,20,56,40,31,50,40,46,42,29,19,36,25,22,17,19,26,
            30,20,15,21,11,8,8,19,5,8,8,11,11,8,3,9,5,4,7,3,6,3,5,4,5,6
        )
        val ayahUrls = linkedMapOf<Int, List<String>>()
        for (surah in 1..114) {
            val root = requestJson("https://api.alquran.cloud/v1/surah/$surah/${edition.identifier}")
                ?: return null
            val ayahs = root.optJSONObject("data")?.optJSONArray("ayahs") ?: return null
            if (ayahs.length() != expectedAyahCounts[surah - 1]) return null
            val urls = mutableListOf<String>()
            for (index in 0 until ayahs.length()) {
                val url = ayahs.optJSONObject(index)?.optString("audio").orEmpty()
                if (!url.startsWith("https://")) return null
                urls += url
            }
            ayahUrls[surah] = urls
        }
        return edition.copy(
            riwayaId = "hafs",
            riwayaEvidence = "AlQuran Cloud audio catalogue selected as the app's Hafs source",
            sourceId = "AlQuran Cloud",
            surahNumbers = (1..114).toList(),
            ayahAudioUrlsBySurah = ayahUrls
        )
    }

    private suspend fun getCompleteQuranpediaEditions(riwayaId: String): List<AudioReciterEdition> =
        withContext(Dispatchers.IO) {
            val apiRiwaya = when (riwayaId) {
                "shuba" -> "shubah"
                "qaloon" -> "qalun"
                "duri_abu_amr" -> "duri_an_abu_amr"
                else -> riwayaId
            }
            val mushafCatalogue = requestJson("$quranpediaBaseUrl/v2/surahs?mushaf=$apiRiwaya")
                ?: error("تعذر التحقق من مصحف الرواية")
            val mushafMeta = mushafCatalogue.optJSONObject("meta")?.optJSONObject("mushaf")
                ?: error("هوية مصحف الرواية غير متاحة")
            val expectedMushafId = mushafMeta.optInt("id", -1)
            require(expectedMushafId > 0) { "هوية مصحف الرواية غير متاحة" }
            val mushafSurahs = mushafCatalogue.optJSONArray("data")
                ?: error("فهرس سور الرواية غير متاح")
            require(mushafSurahs.length() == 114)
            val expectedAyahCounts = (0 until mushafSurahs.length()).associate { index ->
                val surah = mushafSurahs.getJSONObject(index)
                val number = surah.optInt("surah", -1)
                require(number == index + 1)
                number to surah.optInt("ayah_count", -1)
            }
            require(expectedAyahCounts.values.all { it > 0 })
            val root = requestJson("$quranpediaBaseUrl/v2/reciters?riwayah=$apiRiwaya")
                ?: error("تعذر تحميل قراء الرواية من Quranpedia")
            val reciters = root.optJSONArray("data") ?: JSONArray()
            val output = mutableListOf<AudioReciterEdition>()
            for (index in 0 until reciters.length()) {
                val reciter = reciters.optJSONObject(index) ?: continue
                val recitations = reciter.optJSONArray("recitations") ?: continue
                for (recitationIndex in 0 until recitations.length()) {
                    val item = recitations.optJSONObject(recitationIndex) ?: continue
                    if (item.optString("riwayah") != apiRiwaya ||
                        item.optString("files") != "surah" ||
                        item.optInt("mushaf_id", -1) != expectedMushafId
                    ) continue
                    val recitationId = item.optInt("id", -1)
                    if (recitationId <= 0) continue
                    val files = requestJson("$quranpediaBaseUrl/v2/recitations/$recitationId/surahs")
                        ?: continue
                    val data = files.optJSONArray("data") ?: continue
                    val surahUrls = linkedMapOf<Int, String>()
                    for (fileIndex in 0 until data.length()) {
                        val file = data.optJSONObject(fileIndex) ?: continue
                        val surah = file.optInt("surah", -1)
                        val url = file.optString("url")
                        val expectedCount = expectedAyahCounts[surah] ?: continue
                        if (surah !in 1..114 || !url.startsWith("https://")) continue
                        val timings = file.optJSONArray("ayahs") ?: continue
                        var previousVerse = 0
                        val timedVerses = mutableListOf<Int>()
                        var validTimings = true
                        for (timingIndex in 0 until timings.length()) {
                            val timing = timings.optJSONObject(timingIndex)
                            if (timing == null) {
                                validTimings = false
                                break
                            }
                            val key = timing.optString("key")
                            val keySurah = key.substringBefore(":").toIntOrNull()
                            val verse = key.substringAfter(":", "").toIntOrNull() ?: -1
                            val start = timing.optLong("start_ms", -1L)
                            val end = timing.optLong("end_ms", -1L)
                            if (keySurah != surah || verse !in 1..expectedCount ||
                                verse < previousVerse || start < 0L || end <= start
                            ) {
                                validTimings = false
                                break
                            }
                            previousVerse = verse
                            timedVerses += verse
                        }
                        if (validTimings && timedVerses.distinct().sorted() == (1..expectedCount).toList()) {
                            surahUrls[surah] = url
                        }
                    }
                    val coverage = surahUrls.keys.sorted()
                    val metaTotal = files.optJSONObject("meta")?.optInt("total", -1) ?: -1
                    if (metaTotal != 114 || coverage != (1..114).toList()) continue
                    output += AudioReciterEdition(
                        identifier = "quranpedia:$recitationId",
                        name = reciter.optString("name_ar").ifBlank { item.optString("reciter_ar") },
                        englishName = reciter.optString("name_en").ifBlank { item.optString("reciter_en") },
                        language = "ar",
                        format = "audio",
                        type = "surah",
                        rawDataJson = item.toString(),
                        riwayaId = riwayaId,
                        riwayaEvidence = "$quranpediaBaseUrl/v2/reciters?riwayah=$apiRiwaya",
                        sourceId = "Quranpedia",
                        recitationStyle = item.optString("style").takeIf { it.isNotBlank() && it != "null" },
                        surahNumbers = coverage,
                        surahAudioUrls = surahUrls
                    )
                }
            }
            output.distinctBy { it.identifier }
        }

    private companion object { const val CACHE_TTL_MS = 6L * 60L * 60L * 1000L }

    private fun requestJson(url: String): JSONObject? {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12_000
            readTimeout = 25_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "QuranKareem-Android/0.1")
        }
        return try {
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (status !in 200..299) null else JSONObject(body)
        } catch (_: Exception) {
            null
        } finally {
            connection.disconnect()
        }
    }
}
