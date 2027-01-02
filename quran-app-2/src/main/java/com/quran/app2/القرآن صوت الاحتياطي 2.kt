package com.quran.app2

import org.json.JSONArray

/** المصدر الصوتي الاحتياطي الثاني: MP3Quran. */
internal object QuranAudioBackup2Source {
    private const val API = "https://mp3quran.net/api/v3"

    /** يختار مصحف القارئ نفسه ثم رابط ملف السورة الكامل. */
    fun getSurahAudio(
        surahNumber: Int,
        reciter: QuranAudioRepository.Reciter
    ): QuranAudioRepository.SurahAudio {
        val root = QuranAudioHttp.getJson("$API/reciters?language=eng")
        val reciters = root.optJSONArray("reciters") ?: JSONArray()
        val match = QuranAudioHttp.findExactReciter(reciters, reciter)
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
            if (hasSurah) {
                candidates += server.trimEnd('/') + "/" +
                    surahNumber.toString().padStart(3, '0') + ".mp3"
            }
        }

        val url = candidates.firstOrNull { QuranAudioHttp.isReachable(it) }
            ?: error("لا يوجد ملف كامل لهذه السورة في مصاحف القارئ على MP3Quran")
        return QuranAudioRepository.SurahAudio(
            surahNumber, reciter, QuranAudioRepository.Provider.MP3QURAN, url
        )
    }
}
