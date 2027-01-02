package com.quran.app.data.local

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackAutoSaveStorePolicyTest {
    @Test
    fun prefetchLimitIsBoundedToCurrentAndTwoFollowingAyahs() {
        val current = 7
        val count = 286
        val end = (current + PlaybackAutoSaveStore.PREFETCH_AHEAD).coerceAtMost(count)
        assertEquals(listOf(7, 8, 9), (current..end).toList())
    }

    @Test
    fun finalAyahDoesNotPrefetchPastSurahBoundary() {
        val current = 286
        val end = (current + PlaybackAutoSaveStore.PREFETCH_AHEAD).coerceAtMost(286)
        assertEquals(listOf(286), (current..end).toList())
    }
}
