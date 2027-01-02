package com.quran.app.domain.model

/**
 * Structurally validated source candidate. This is NOT proof of riwaya compatibility
 * or redistribution/licensing permission, so it must not be passed to the player.
 */
data class AudioTrackCandidate(
    val surahNumber: Int,
    val verseNumber: Int,
    val globalAyahNumber: Int,
    val editionId: String,
    val editionName: String,
    val audioUrl: String,
    val sourceId: String
)
