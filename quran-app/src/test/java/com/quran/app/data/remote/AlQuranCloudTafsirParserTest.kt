package com.quran.app.data.remote

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class AlQuranCloudTafsirParserTest {
    private fun response(
        surah: Int = 1,
        count: Int = 2,
        verseNumbers: List<Int> = listOf(1, 2),
        texts: List<String> = listOf("تفسير الآية الأولى", "تفسير الآية الثانية")
    ) = JSONObject().apply {
        put("code", 200)
        put("status", "OK")
        put("data", JSONObject().apply {
            put("number", surah)
            put("numberOfAyahs", count)
            put("ayahs", org.json.JSONArray().apply {
                verseNumbers.forEachIndexed { index, number ->
                    put(JSONObject().apply {
                        put("numberInSurah", number)
                        put("text", texts[index])
                    })
                }
            })
        })
    }

    @Test fun parsesCompleteSurahAndPreservesProviderText() {
        val result = AlQuranCloudTafsirParser.parse(response(), 1)
        assertEquals(listOf(1, 2), result.map { it.verseNumber })
        assertEquals("تفسير الآية الأولى", result.first().text)
        assertEquals("ar.muyassar", result.first().edition)
        assertEquals("AlQuran Cloud · King Fahd Complex · ar.muyassar", result.first().sourceId)
    }

    @Test fun rejectsDifferentSurah() {
        assertThrows(IllegalArgumentException::class.java) {
            AlQuranCloudTafsirParser.parse(response(surah = 2), 1)
        }
    }

    @Test fun rejectsIncompleteAyahList() {
        assertThrows(IllegalArgumentException::class.java) {
            AlQuranCloudTafsirParser.parse(response(count = 3), 1)
        }
    }

    @Test fun rejectsOutOfOrderAyahNumbers() {
        assertThrows(IllegalArgumentException::class.java) {
            AlQuranCloudTafsirParser.parse(response(verseNumbers = listOf(2, 1)), 1)
        }
    }

    @Test fun rejectsEmptyTafsirText() {
        assertThrows(IllegalArgumentException::class.java) {
            AlQuranCloudTafsirParser.parse(response(texts = listOf("", "تفسير")), 1)
        }
    }
}
