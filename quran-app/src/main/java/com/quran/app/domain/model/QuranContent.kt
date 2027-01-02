package com.quran.app.domain.model

/**
 * Domain models intentionally contain no UI or Android framework types.
 * Content must carry provenance before it can be offered as verified Quran data.
 */
data class Surah(
    val number: Int,
    val arabicName: String,
    val verseCount: Int
)

data class QuranVerse(
    val surahNumber: Int,
    val verseNumber: Int,
    val uthmaniText: String,
    val contentVersion: String,
    val sourceId: String,
    val isVerified: Boolean
)

data class VerseTafsir(
    val surahNumber: Int,
    val verseNumber: Int,
    val text: String,
    val edition: String,
    val sourceId: String,
    val isVerified: Boolean
)

data class Reciter(
    val id: String,
    val displayName: String,
    val riwaya: String,
    val sourceId: String,
    val isComplete: Boolean,
    val licenceReference: String?
)
