package com.quran.app.data.local

import android.content.Context
import androidx.core.util.AtomicFile
import com.quran.app.data.remote.CloudAyah
import com.quran.app.domain.model.VerseTafsir
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Durable, app-private cache for ayahs reached during playback.
 *
 * Text and tafsir are saved together as one ayah record. AtomicFile prevents a
 * partially-written record from being treated as saved after process death.
 * Audio is deliberately not copied here until a recording-specific persistent
 * storage licence is verified; permission to stream is not permission to retain.
 */
class PlaybackAutoSaveStore(context: Context) {
    private val root = File(context.applicationContext.filesDir, "quran-library")

    suspend fun savePlaybackWindow(
        surahNumber: Int,
        riwayaId: String,
        currentVerseNumber: Int,
        verses: List<CloudAyah>,
        tafsirByVerse: Map<Int, VerseTafsir>,
        prefetchCount: Int = PREFETCH_AHEAD
    ): Int = withContext(Dispatchers.IO) {
        require(surahNumber in 1..114)
        require(riwayaId.matches(Regex("[A-Za-z0-9_-]{1,40}")))
        require(currentVerseNumber in 1..verses.size)
        require(prefetchCount in 0..2)

        val end = (currentVerseNumber + prefetchCount).coerceAtMost(verses.size)
        var saved = 0
        for (verseNumber in currentVerseNumber..end) {
            val ayah = verses.getOrNull(verseNumber - 1) ?: continue
            val tafsirVerseNumber = ayah.hafsVerseNumber ?: verseNumber
            val tafsir = tafsirByVerse[tafsirVerseNumber] ?: continue
            if (
                ayah.numberInSurah != verseNumber ||
                ayah.text.isBlank() ||
                tafsir.surahNumber != surahNumber ||
                tafsir.verseNumber != tafsirVerseNumber ||
                tafsir.text.isBlank() ||
                !tafsir.isVerified ||
                !tafsir.edition.matches(Regex("[A-Za-z0-9._-]{1,80}")) ||
                tafsir.sourceId != "AlQuran Cloud · ${tafsir.edition}"
            ) continue

            val directory = File(
                File(root, riwayaId),
                "surah-$surahNumber"
            ).apply { mkdirs() }
            val target = File(directory, "tafsir-${tafsir.edition}-ayah-$verseNumber.json")
            val payload = JSONObject().apply {
                put("schemaVersion", SCHEMA_VERSION)
                put("surahNumber", surahNumber)
                put("verseNumber", verseNumber)
                put("hafsVerseNumber", tafsirVerseNumber)
                put("riwayaId", riwayaId)
                put("text", ayah.text)
                put("textSource", ayah.textSource)
                put("globalAyahNumber", ayah.globalNumber)
                put("tafsir", tafsir.text)
                put("tafsirEdition", tafsir.edition)
                put("tafsirSource", tafsir.sourceId)
                put("savedAtEpochMs", System.currentTimeMillis())
                put("audioSaved", false)
            }.toString().toByteArray(Charsets.UTF_8)

            val atomic = AtomicFile(target)
            val output = atomic.startWrite()
            try {
                output.write(payload)
                atomic.finishWrite(output)
                saved++
            } catch (error: Exception) {
                atomic.failWrite(output)
                throw error
            }
        }
        saved
    }

    companion object {
        const val PREFETCH_AHEAD = 2
        const val SCHEMA_VERSION = 1
        const val TEXT_SOURCE = "AlQuran Cloud · quran-uthmani"
    }
}
