package com.quran.app.data.remote

import com.quran.app.domain.model.AudioTrackCandidate
import com.quran.app.domain.model.VerifiedAudioTrack

/**
 * Curated mapping for the six requested reciters. These mappings are restricted
 * to the app's current Hafs selection and retain external riwaya evidence.
 *
 * AlQuran Cloud's terms permit streaming for personal and educational use.
 * This app uses online streaming only; it does not mirror or bundle recordings.
 */
object QuranAudioEditionPolicy {
    private const val EDUCATIONAL_STREAMING_TERMS =
        "https://alquran.cloud/terms-and-conditions"

    private data class Entry(
        val reciterId: String,
        val reciterName: String,
        val editionId: String,
        val riwayaEvidence: String
    )

    private val entries = listOf(
        Entry("husary", "محمود خليل الحصري", "ar.husary",
            "https://www.assabile.com/mahmoud-khalil-al-hussary"),
        Entry("minshawi", "محمد صديق المنشاوي", "ar.minshawi",
            "https://www.assabile.com/mohamed-siddiq-el-minshawi"),
        Entry("abdulbasit", "عبد الباسط عبد الصمد", "ar.abdulbasit",
            "https://www.assabile.com/abdul-basit-abdul-samad"),
        Entry("afasy", "مشاري العفاسي", "ar.alafasy",
            "https://www.assabile.com/mishary-rashid-alafasy"),
        Entry("muaiqly", "ماهر المعيقلي", "ar.mahermuaiqly",
            "https://www.assabile.com/maher-al-muaiqly"),
        Entry("sudais", "عبد الرحمن السديس", "ar.sudais",
            "https://www.assabile.com/abdul-rahman-al-sudais")
    )

    fun editionIdFor(reciterId: String, riwayaId: String): String? {
        if (riwayaId != "hafs") return null
        return entries.firstOrNull { it.reciterId == reciterId || it.editionId == reciterId }?.editionId
    }

    fun reciterNameFor(reciterId: String): String? =
        entries.firstOrNull { it.reciterId == reciterId || it.editionId == reciterId }?.reciterName

    /**
     * Only editions with an explicit app-side compatibility record are shown
     * for a riwaya. AlQuran Cloud's edition endpoint does not publish riwaya
     * metadata, so unknown editions must never be inferred compatible.
     */
    fun supportedEditionIdsFor(riwayaId: String): Set<String> =
        when (riwayaId) {
            "hafs" -> entries.mapTo(linkedSetOf()) { it.editionId }
            else -> emptySet()
        }

    fun isEditionSupported(editionId: String, riwayaId: String): Boolean =
        editionId in supportedEditionIdsFor(riwayaId)

    fun compatibleEditions(
        editions: List<AudioReciterEdition>,
        riwayaId: String
    ): List<AudioReciterEdition> {
        val allowedIds = supportedEditionIdsFor(riwayaId)
        return editions.filter { it.identifier in allowedIds }
    }

    fun toVerifiedTracks(
        candidates: List<AudioTrackCandidate>,
        reciterId: String,
        riwayaId: String
    ): List<VerifiedAudioTrack> {
        require(riwayaId == "hafs") { "لا توجد سياسة تحقق معتمدة لهذه الرواية" }
        val entry = entries.firstOrNull { it.reciterId == reciterId || it.editionId == reciterId }
            ?: error("هذا الإصدار الصوتي لم يُتحقق بعد من هويته وروايته وحقوق استخدامه")
        require(candidates.isNotEmpty())
        require(candidates.all { it.editionId == entry.editionId && it.sourceId == "AlQuran Cloud" })
        require(candidates.map { it.verseNumber } == (1..candidates.size).toList())
        require(candidates.map { it.globalAyahNumber }.zipWithNext().all { (a, b) -> b == a + 1 })

        return candidates.map { candidate ->
            VerifiedAudioTrack(
                surahNumber = candidate.surahNumber,
                verseNumber = candidate.verseNumber,
                globalAyahNumber = candidate.globalAyahNumber,
                audioUrl = candidate.audioUrl,
                reciterId = entry.reciterId,
                reciterName = entry.reciterName,
                riwayaId = riwayaId,
                riwayaEvidenceReference = entry.riwayaEvidence,
                licenceEvidenceReference = EDUCATIONAL_STREAMING_TERMS,
                sourceId = candidate.sourceId
            )
        }
    }
}
