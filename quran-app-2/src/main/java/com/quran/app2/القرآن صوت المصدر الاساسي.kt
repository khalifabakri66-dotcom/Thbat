package com.quran.app2

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** المصدر الصوتي الأساسي: AlQuran Cloud. */
internal object QuranAudioPrimarySource {
    private const val API = "https://api.alquran.cloud/v1"
    private const val SURAH_CDN = "https://cdn.islamic.network/quran/audio-surah/128"

    /** يحافظ على ترتيب AlQuran Cloud كما يعيده المصدر. */
    fun getReciters(): List<QuranAudioRepository.Reciter> {
        val root = QuranAudioHttp.getJson("$API/edition/format/audio")
        check(root.optString("code") == "200") { "تعذّر تحميل قائمة قراء AlQuran Cloud" }
        val data = root.getJSONArray("data")
        return buildList {
            for (index in 0 until data.length()) {
                val item = data.getJSONObject(index)
                val identifier = item.optString("identifier").trim()
                if (identifier.isNotEmpty()) {
                    val arabicName = item.optString("name").trim()
                    val englishName = item.optString("englishName").trim()
                    add(
                        QuranAudioRepository.Reciter(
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

    /** رابط MP3 واحد للسورة كاملة. */
    fun getSurahAudio(
        surahNumber: Int,
        reciter: QuranAudioRepository.Reciter
    ): QuranAudioRepository.SurahAudio {
        val edition = reciter.editionIdentifier
        check(edition.isNotBlank()) { "معرّف إصدار القارئ غير متاح" }
        val url = "$SURAH_CDN/$edition/$surahNumber.mp3"
        check(QuranAudioHttp.isReachable(url)) { "ملف السورة غير متاح لهذا الإصدار على CDN" }
        return QuranAudioRepository.SurahAudio(
            surahNumber, reciter, QuranAudioRepository.Provider.ALQURAN_CLOUD, url
        )
    }
}
