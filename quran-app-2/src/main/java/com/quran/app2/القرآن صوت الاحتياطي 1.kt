package com.quran.app2

import org.json.JSONArray

/** المصدر الصوتي الاحتياطي الأول: Quran Foundation. */
internal object QuranAudioBackup1Source {
    private const val API = "https://api.quran.com/api/v4"

    /** يعيد ملف الفصل/السورة كاملاً للقارئ المطابق، لا ملفات آيات منفصلة. */
    fun getSurahAudio(
        surahNumber: Int,
        reciter: QuranAudioRepository.Reciter
    ): QuranAudioRepository.SurahAudio {
        val root = QuranAudioHttp.getJson("$API/resources/chapter_reciters?language=ar")
        val items = root.optJSONArray("chapter_reciters")
            ?: root.optJSONArray("reciters")
            ?: root.optJSONArray("data")
            ?: JSONArray()
        val match = QuranAudioHttp.findExactReciter(items, reciter)
            ?: error("القارئ نفسه غير موجود في قائمة Quran Foundation")
        val reciterId = match.optInt("id", -1)
        check(reciterId > 0) { "معرّف قارئ Quran Foundation غير صالح" }

        val response = QuranAudioHttp.getJson("$API/chapter_recitations/$reciterId/$surahNumber")
        val audio = response.optJSONObject("audio_file")
            ?: response.optJSONObject("audioFile")
            ?: error("لم يرجع Quran Foundation ملفاً كاملاً للسورة")
        val url = audio.optString("audio_url").ifBlank { audio.optString("url") }
        check(url.startsWith("https://") || url.startsWith("http://")) {
            "رابط ملف السورة غير موجود في استجابة Quran Foundation"
        }
        return QuranAudioRepository.SurahAudio(
            surahNumber = surahNumber,
            reciter = reciter,
            provider = QuranAudioRepository.Provider.QURAN_FOUNDATION,
            url = if (url.startsWith("//")) "https:$url" else url,
            durationMs = audio.optLong("duration", -1).takeIf { it > 0 },
            fileSizeBytes = audio.optLong("file_size", -1).takeIf { it > 0 }
        )
    }
}
