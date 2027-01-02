package com.quran.app.data.remote

import com.quran.app.domain.model.AudioTrackCandidate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class QuranAudioEditionPolicyTest {
    @Test
    fun mapsOnlySupportedRecitersToHafsEditions() {
        assertEquals("ar.husary", QuranAudioEditionPolicy.editionIdFor("husary", "hafs"))
        assertEquals("ar.minshawi", QuranAudioEditionPolicy.editionIdFor("minshawi", "hafs"))
        assertEquals("ar.abdulbasit", QuranAudioEditionPolicy.editionIdFor("abdulbasit", "hafs"))
        assertEquals("ar.alafasy", QuranAudioEditionPolicy.editionIdFor("afasy", "hafs"))
        assertEquals("ar.mahermuaiqly", QuranAudioEditionPolicy.editionIdFor("muaiqly", "hafs"))
        assertEquals("ar.sudais", QuranAudioEditionPolicy.editionIdFor("sudais", "hafs"))
        assertEquals("ar.husary", QuranAudioEditionPolicy.editionIdFor("ar.husary", "hafs"))
        assertEquals("محمود خليل الحصري", QuranAudioEditionPolicy.reciterNameFor("ar.husary"))
    }

    @Test
    fun exposesOnlyRiwayaCompatibleEditions() {
        assertEquals(
            setOf("ar.husary", "ar.minshawi", "ar.abdulbasit", "ar.alafasy", "ar.mahermuaiqly", "ar.sudais"),
            QuranAudioEditionPolicy.supportedEditionIdsFor("hafs")
        )
        listOf("shuba", "warsh", "qaloon", "duri_abu_amr", "susi").forEach { riwaya ->
            assertEquals(emptySet<String>(), QuranAudioEditionPolicy.supportedEditionIdsFor(riwaya))
        }
        assertEquals(true, QuranAudioEditionPolicy.isEditionSupported("ar.husary", "hafs"))
        assertEquals(false, QuranAudioEditionPolicy.isEditionSupported("ar.husary", "warsh"))
    }

    @Test
    fun compatibleEditionFilteringPreservesProviderOrder() {
        val providerOrder = listOf(
            AudioReciterEdition("ar.sudais", "السديس", "Sudais", "ar", "versebyverse", type = "versebyverse"),
            AudioReciterEdition("ar.unknown", "قارئ غير مدرج", "Unknown", "ar", "versebyverse", type = "versebyverse"),
            AudioReciterEdition("ar.husary", "الحصري", "Husary", "ar", "versebyverse", type = "versebyverse")
        )
        assertEquals(
            listOf("ar.sudais", "ar.husary"),
            QuranAudioEditionPolicy.compatibleEditions(providerOrder, "hafs").map { it.identifier }
        )
        assertEquals(emptyList<AudioReciterEdition>(),
            QuranAudioEditionPolicy.compatibleEditions(providerOrder, "warsh"))
    }

    @Test
    fun refusesUnknownRecitersAndUnsupportedRiwayat() {
        assertNull(QuranAudioEditionPolicy.editionIdFor("unknown", "hafs"))
        assertNull(QuranAudioEditionPolicy.editionIdFor("husary", "warsh"))
    }

    @Test
    fun rejectsCandidateFromDifferentEdition() {
        val candidate = AudioTrackCandidate(
            surahNumber = 1,
            verseNumber = 1,
            globalAyahNumber = 1,
            editionId = "ar.alafasy",
            editionName = "Mishary Alafasy",
            audioUrl = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/1.mp3",
            sourceId = "AlQuran Cloud"
        )
        assertThrows(IllegalArgumentException::class.java) {
            QuranAudioEditionPolicy.toVerifiedTracks(
                candidates = listOf(candidate),
                reciterId = "husary",
                riwayaId = "hafs"
            )
        }
    }

    @Test
    fun convertsContiguousMatchingCandidatesToEvidenceBearingTracks() {
        val candidates = listOf(
            AudioTrackCandidate(1, 1, 1, "ar.husary", "Mahmoud Khalil Al-Husary",
                "https://cdn.islamic.network/quran/audio/128/ar.husary/1.mp3", "AlQuran Cloud"),
            AudioTrackCandidate(1, 2, 2, "ar.husary", "Mahmoud Khalil Al-Husary",
                "https://cdn.islamic.network/quran/audio/128/ar.husary/2.mp3", "AlQuran Cloud")
        )
        val tracks = QuranAudioEditionPolicy.toVerifiedTracks(candidates, "husary", "hafs")
        assertEquals(2, tracks.size)
        assertEquals("hafs", tracks.first().riwayaId)
        assertEquals("husary", tracks.first().reciterId)
        assertEquals(2, tracks.last().verseNumber)
        assertEquals("AlQuran Cloud", tracks.first().sourceId)
    }
}
