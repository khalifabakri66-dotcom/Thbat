package com.quran.app.data.remote

import android.graphics.Typeface
import androidx.compose.ui.text.font.FontFamily
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Retrieves Quran text in the selected riwaya's own mushaf and ayah numbering.
 * hafs_ayahs is retained as a cross-reference for the existing tafsir catalogue.
 */
data class QuranpediaSurahText(val ayahs: List<CloudAyah>, val fontUrl: String)

class QuranpediaRiwayaTextRepository(
    private val baseUrl: String = "https://api.quranpedia.net"
) {
    suspend fun getSurahText(surahNumber: Int, riwayaId: String): QuranpediaSurahText =
        withContext(Dispatchers.IO) {
            require(surahNumber in 1..114)
            val mushaf = when (riwayaId) {
                "warsh" -> "warsh"
                "qaloon" -> "qalun"
                "duri_abu_amr" -> "duri_an_abu_amr"
                "susi" -> "susi"
                "shuba" -> "shubah"
                else -> error("لا يوجد مصحف نصي معتمد لهذه الرواية")
            }
            val root = request("$baseUrl/v2/surahs/$surahNumber/ayahs?mushaf=$mushaf")
            val meta = root.optJSONObject("meta") ?: error("بيانات المصحف غير مكتملة")
            val mushafMeta = meta.optJSONObject("mushaf") ?: error("هوية المصحف غير متاحة")
            val returnedRiwaya = mushafMeta.optString("riwayah")
            val mushafId = mushafMeta.optInt("id", -1)
            require(returnedRiwaya == mushaf && mushafId > 0) { "أعاد المصدر نصاً من رواية مختلفة" }
            val data = root.optJSONArray("data") ?: error("لم يُرجع المصدر آيات السورة")
            val total = meta.optInt("total", -1)
            require(total > 0 && data.length() == total) { "نص السورة غير مكتمل" }

            val ayahs = buildList(data.length()) {
                for (index in 0 until data.length()) {
                    val item = data.getJSONObject(index)
                    val verse = item.optInt("ayah", -1)
                    require(item.optInt("surah", -1) == surahNumber && verse == index + 1) {
                        "ترقيم آيات الرواية غير متسلسل"
                    }
                    val hafsKey = item.optString("hafs_ayahs")
                    val hafsVerse = hafsKey.substringAfter(':', "").substringBefore('-')
                        .toIntOrNull()
                    val hafsSurah = hafsKey.substringBefore(':').toIntOrNull()
                    require(hafsSurah == surahNumber && hafsVerse != null) {
                        "تعذر مطابقة آية الرواية مع مرجع حفص"
                    }
                    val global = hafsGlobalNumber(surahNumber, hafsVerse)
                    add(
                        CloudAyah(
                            globalNumber = global,
                            numberInSurah = verse,
                            text = item.getString("text"),
                            hafsVerseNumber = hafsVerse,
                            mushafId = mushafId,
                            textSource = "Quranpedia · $mushaf"
                        )
                    )
                }
            }
            val fontUrl = mushafMeta.optString("font_url")
            require(fontUrl.startsWith("https://")) { "خط المصحف الخاص بالرواية غير متاح" }
            QuranpediaSurahText(ayahs, fontUrl)
        }

    suspend fun loadFontFamily(fontUrl: String, cacheDir: File): FontFamily =
        withContext(Dispatchers.IO) {
            require(fontUrl.startsWith("https://") && URL(fontUrl).host == "api.quranpedia.net")
            val target = File(cacheDir, "quran-mushaf-${fontUrl.substringAfterLast('/').substringBefore('.')}.ttf")
            if (!target.isFile || target.length() == 0L) {
                val connection = (URL(fontUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 12_000
                    readTimeout = 20_000
                    setRequestProperty("User-Agent", "QuranKareem-Android/0.1")
                }
                try {
                    check(connection.responseCode in 200..299) { "تعذر تحميل خط المصحف" }
                    val temp = File(target.parentFile, target.name + ".part")
                    temp.delete()
                    connection.inputStream.use { input -> temp.outputStream().use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var totalBytes = 0L
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            totalBytes += count
                            check(totalBytes <= 8L * 1024L * 1024L) { "حجم خط المصحف غير متوقع" }
                            output.write(buffer, 0, count)
                        }
                    } }
                    target.delete()
                    check(temp.length() > 0L && temp.renameTo(target)) { "تعذر حفظ خط المصحف" }
                } finally {
                    connection.disconnect()
                }
            }
            FontFamily(Typeface.createFromFile(target))
        }

    private fun hafsGlobalNumber(surah: Int, verse: Int): Int {
        require(surah in 1..114 && verse in 1..ayahCounts[surah - 1])
        return ayahCounts.take(surah - 1).sum() + verse
    }

    private fun request(url: String): JSONObject {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12_000
            readTimeout = 20_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "QuranKareem-Android/0.1")
        }
        return try {
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            check(status in 200..299) { "تعذر تحميل نص الرواية (HTTP $status)" }
            JSONObject(body)
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        val ayahCounts = intArrayOf(
            7,286,200,176,120,165,206,75,129,109,123,111,43,52,99,128,111,110,98,135,
            112,78,118,64,77,227,93,88,69,60,34,30,73,54,45,83,182,88,75,85,54,53,
            89,59,37,35,38,29,18,45,60,49,62,55,78,96,29,22,24,13,14,11,11,18,12,
            12,30,52,52,44,28,28,20,56,40,31,50,40,46,42,29,19,36,25,22,17,19,26,
            30,20,15,21,11,8,8,19,5,8,8,11,11,8,3,9,5,4,7,3,6,3,5,4,5,6
        )
    }
}
