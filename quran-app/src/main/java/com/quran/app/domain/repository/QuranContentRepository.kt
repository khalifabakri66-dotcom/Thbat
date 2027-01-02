package com.quran.app.domain.repository

import com.quran.app.domain.model.QuranVerse
import com.quran.app.domain.model.Reciter
import com.quran.app.domain.model.Surah
import com.quran.app.domain.model.VerseTafsir
import kotlinx.coroutines.flow.Flow

/**
 * Repository contracts isolate the app from a particular Quran API or audio host.
 * Implementations must reject unverified or incomplete content.
 */
interface QuranContentRepository {
    fun observeSurahs(): Flow<List<Surah>>
    suspend fun getVerse(surahNumber: Int, verseNumber: Int): QuranVerse?
    suspend fun getTafsir(surahNumber: Int, verseNumber: Int): VerseTafsir?
    fun observeReciters(): Flow<List<Reciter>>
}
