package com.quran.app2

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * نقطة الدخول الموحدة للصوت.
 * تفاصيل كل مزود موجودة في ملف مستقل:
 * - الصوت المصدر الاساسي.kt
 * - الصوت الاحتياطي 1.kt
 * - الصوت الاحتياطي 2.kt
 */
object QuranAudioRepository {
    enum class Provider { ALQURAN_CLOUD, QURAN_FOUNDATION, MP3QURAN }

    data class Reciter(
        val id: String,
        val name: String,
        val provider: Provider = Provider.ALQURAN_CLOUD,
        val editionIdentifier: String = id,
        val englishName: String = "",
        val audioBitrate: Int = 128
    )

    /** ملف واحد كامل للسورة، وليس قائمة مقاطع آيات. */
    data class SurahAudio(
        val surahNumber: Int,
        val reciter: Reciter,
        val provider: Provider,
        val url: String,
        val durationMs: Long? = null,
        val fileSizeBytes: Long? = null
    )

    /** قائمة القراء الأساسية وترتيبها يأتيان من AlQuran Cloud. */
    suspend fun getReciters(): List<Reciter> = withContext(Dispatchers.IO) {
        QuranAudioPrimarySource.getReciters()
    }

    /** يحاول المصدر الأساسي ثم الاحتياطي 1 ثم الاحتياطي 2 للقارئ نفسه. */
    suspend fun getSurahAudio(surahNumber: Int, reciter: Reciter): SurahAudio =
        withContext(Dispatchers.IO) {
            require(surahNumber in 1..114) { "رقم السورة يجب أن يكون بين 1 و114" }
            val failures = mutableListOf<String>()

            val attempts: List<Pair<Provider, () -> SurahAudio>> = listOf(
                Provider.ALQURAN_CLOUD to { QuranAudioPrimarySource.getSurahAudio(surahNumber, reciter) },
                Provider.QURAN_FOUNDATION to { QuranAudioBackup1Source.getSurahAudio(surahNumber, reciter) },
                Provider.MP3QURAN to { QuranAudioBackup2Source.getSurahAudio(surahNumber, reciter) }
            )

            for ((provider, load) in attempts) {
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
}
