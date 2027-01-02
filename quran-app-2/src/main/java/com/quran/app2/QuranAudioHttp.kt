package com.quran.app2

import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/** أدوات HTTP مشتركة لمصادر الصوت الثلاثة. */
internal object QuranAudioHttp {
    private const val CONNECT_TIMEOUT_MS = 12_000
    private const val READ_TIMEOUT_MS = 20_000

    fun findExactReciter(
        items: JSONArray,
        requested: QuranAudioRepository.Reciter
    ): JSONObject? {
        val acceptedNames = setOf(
            normalizeName(requested.name),
            normalizeName(requested.englishName)
        ).filter { it.isNotBlank() }.toSet()
        if (acceptedNames.isEmpty()) return null

        for (index in 0 until items.length()) {
            val item = items.optJSONObject(index) ?: continue
            val names = listOf(
                item.optString("name"),
                item.optString("reciter_name"),
                item.optString("englishName"),
                item.optString("english_name")
            ).map(::normalizeName)
            if (names.any { it.isNotBlank() && it in acceptedNames }) return item
        }
        return null
    }

    private fun normalizeName(value: String): String =
        value.lowercase(Locale.ROOT)
            .replace(Regex("[\\u064B-\\u065F\\u0670]"), "")
            .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
            .trim()
            .replace(Regex("\\s+"), " ")

    fun isReachable(url: String): Boolean {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "HEAD"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Thbat-Quran-Android")
        }
        return try {
            connection.responseCode in 200..299
        } finally {
            connection.disconnect()
        }
    }

    fun getText(endpoint: String): String {
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Thbat-Quran-Android")
        }
        try {
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.use { input ->
                BufferedReader(InputStreamReader(input, Charsets.UTF_8)).use { it.readText() }
            }.orEmpty()
            check(status in 200..299) { "HTTP $status من $endpoint" }
            return body
        } finally {
            connection.disconnect()
        }
    }

    fun getJson(endpoint: String): JSONObject {
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "Thbat-Quran-Android")
        }
        try {
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.use { input ->
                BufferedReader(InputStreamReader(input, Charsets.UTF_8)).use { it.readText() }
            }.orEmpty()
            check(status in 200..299) { "HTTP $status من $endpoint: ${body.take(140)}" }
            return JSONObject(body)
        } finally {
            connection.disconnect()
        }
    }
}
