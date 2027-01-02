package com.quran.app2

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * التفسير الميسّر — نسخة محلية تعمل دون اتصال بالإنترنت.
 *
 * المصدر: AlQuran Cloud، الإصدار ar.muyassar
 * العمل: التفسير الميسّر، مجمع الملك فهد لطباعة المصحف الشريف.
 * بيانات التفسير محفوظة في assets/tafsir-muyassar.json دون تعديل للنصوص.
 * المصدر الأصلي: https://api.alquran.cloud/v1/quran/ar.muyassar
 */
object TafsirRepository {
    const val SOURCE_ATTRIBUTION =
        "التفسير الميسّر — مجمع الملك فهد لطباعة المصحف الشريف، عبر AlQuran Cloud (ar.muyassar)."

    data class TafsirAyah(
        val surahNumber: Int,
        val ayahNumber: Int,
        val text: String
    )

    @Volatile
    private var cachedData: List<List<String>>? = null

    /** يرجع تفسير آية محددة من النسخة المضمّنة، دون الحاجة إلى الإنترنت. */
    fun getAyahTafsir(context: Context, surahNumber: Int, ayahNumber: Int): TafsirAyah {
        require(surahNumber in 1..114) { "رقم السورة يجب أن يكون بين 1 و114" }
        val surah = load(context)[surahNumber - 1]
        require(ayahNumber in 1..surah.size) { "رقم الآية خارج نطاق السورة" }
        return TafsirAyah(surahNumber, ayahNumber, surah[ayahNumber - 1])
    }

    /** يرجع جميع تفاسير آيات السورة بالترتيب. */
    fun getSurahTafsir(context: Context, surahNumber: Int): List<TafsirAyah> {
        require(surahNumber in 1..114) { "رقم السورة يجب أن يكون بين 1 و114" }
        return load(context)[surahNumber - 1].mapIndexed { index, text ->
            TafsirAyah(surahNumber, index + 1, text)
        }
    }

    /** عدد الآيات التي يتوفر لها تفسير في سورة محددة. */
    fun getAyahCount(context: Context, surahNumber: Int): Int {
        require(surahNumber in 1..114) { "رقم السورة يجب أن يكون بين 1 و114" }
        return load(context)[surahNumber - 1].size
    }

    private fun load(context: Context): List<List<String>> {
        cachedData?.let { return it }
        return synchronized(this) {
            cachedData?.let { return@synchronized it }
            val json = context.applicationContext.assets.open("tafsir-muyassar.json")
                .bufferedReader(Charsets.UTF_8).use { it.readText() }
            val root = JSONObject(json)
            check(root.optString("edition") == "ar.muyassar") {
                "مصدر ملف التفسير غير مطابق"
            }
            val surahsJson = root.getJSONArray("surahs")
            check(surahsJson.length() == 114) { "ملف التفسير لا يحتوي على 114 سورة" }
            val surahs = ArrayList<List<String>>(114)
            var totalAyahs = 0
            for (surahIndex in 0 until surahsJson.length()) {
                val ayahsJson: JSONArray = surahsJson.getJSONArray(surahIndex)
                val ayahs = ArrayList<String>(ayahsJson.length())
                for (ayahIndex in 0 until ayahsJson.length()) {
                    val text = ayahsJson.getString(ayahIndex)
                    check(text.isNotBlank()) {
                        "تفسير فارغ في السورة ${surahIndex + 1}، الآية ${ayahIndex + 1}"
                    }
                    ayahs += text
                }
                totalAyahs += ayahs.size
                surahs += ayahs
            }
            check(totalAyahs == 6236) { "عدد نصوص التفسير غير مكتمل: $totalAyahs" }
            surahs.also { cachedData = it }
        }
    }
}
