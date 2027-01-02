package com.quran.app.domain.model

/**
 * A track may enter the player only after the content layer has verified
 * completeness, reciter identity, riwaya compatibility and permitted use.
 * Evidence references are retained for auditability.
 */
data class VerifiedAudioTrack(
    val surahNumber: Int,
    val verseNumber: Int,
    val globalAyahNumber: Int,
    val audioUrl: String,
    val reciterId: String,
    val reciterName: String,
    val riwayaId: String,
    val riwayaEvidenceReference: String,
    val licenceEvidenceReference: String,
    val sourceId: String,
    val clipStartMs: Long = 0L,
    val clipEndMs: Long? = null
) {
    init {
        require(surahNumber in 1..114)
        require(verseNumber > 0 && globalAyahNumber in 1..6236)
        require(audioUrl.startsWith("https://"))
        require(reciterId.isNotBlank() && reciterName.isNotBlank())
        require(riwayaId.isNotBlank() && riwayaEvidenceReference.isNotBlank())
        require(licenceEvidenceReference.isNotBlank() && sourceId.isNotBlank())
        require(clipStartMs >= 0L)
        require(clipEndMs == null || clipEndMs > clipStartMs)
    }
}
