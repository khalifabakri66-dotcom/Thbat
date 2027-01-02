package com.quran.app.data.remote

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class AlQuranCloudTafsirEditionsParserTest {
    @Test fun preservesProviderOrderAndFiltersToArabicTextTafsir() {
        val root = JSONObject().apply {
            put("code", 200); put("status", "OK")
            put("data", org.json.JSONArray().apply {
                put(item("ar.ibnkathir", "ابن كثير", "tafsir"))
                put(item("en.sahih", "Sahih", "translation", "en"))
                put(item("ar.muyassar", "التفسير الميسّر", "tafsir"))
                put(item("ar.audio", "صوت", "tafsir", format = "audio"))
                put(item("ar.ibnkathir", "مكرر", "tafsir"))
            })
        }
        val result = AlQuranCloudTafsirEditionsParser.parse(root)
        assertEquals(listOf("ar.ibnkathir", "ar.muyassar"), result.map { it.identifier })
        assertEquals("ابن كثير", result.first().displayName)
    }

    @Test fun rejectsUnsuccessfulAndEmptyCatalogues() {
        assertThrows(IllegalArgumentException::class.java) {
            AlQuranCloudTafsirEditionsParser.parse(JSONObject().put("code", 500))
        }
        val empty = JSONObject().apply {
            put("code", 200); put("status", "OK"); put("data", org.json.JSONArray())
        }
        assertThrows(IllegalArgumentException::class.java) {
            AlQuranCloudTafsirEditionsParser.parse(empty)
        }
    }

    private fun item(id: String, name: String, type: String, language: String = "ar", format: String = "text") =
        JSONObject().apply {
            put("identifier", id); put("name", name); put("englishName", "")
            put("language", language); put("format", format); put("type", type)
        }
}
