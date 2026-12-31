package com.thabat.app.data.calendar

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.util.Locale

data class HijriDateDisplay(
    val day: Int,
    val month: Int,
    val year: Int,
    val sourceLabel: String
) {
    val formattedArabic: String
        get() = "$day ${ARABIC_MONTHS.getOrElse(month - 1) { "الشهر" }} $year هـ"

    companion object {
        private val ARABIC_MONTHS = listOf("محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة")
    }
}

object HijriCalendarRepository {
    private const val PREFS = "thabat_hijri_cache"
    private const val CACHE_GREGORIAN_DATE = "gregorian_date"
    private const val CACHE_DAY = "hijri_day"
    private const val CACHE_MONTH = "hijri_month"
    private const val CACHE_YEAR = "hijri_year"
    private val dateFormatter = DateTimeFormatter.ofPattern("dd-MM-yyyy", Locale.ROOT)

    suspend fun load(context: Context, gregorianDate: LocalDate, offsetDays: Int): HijriDateDisplay =
        withContext(Dispatchers.IO) {
            val adjustedDate = gregorianDate.plusDays(offsetDays.toLong())
            val preferences = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val key = adjustedDate.toString()
            if (preferences.getString(CACHE_GREGORIAN_DATE, null) == key) {
                val cachedDay = preferences.getInt(CACHE_DAY, 0)
                val cachedMonth = preferences.getInt(CACHE_MONTH, 0)
                val cachedYear = preferences.getInt(CACHE_YEAR, 0)
                if (cachedDay in 1..30 && cachedMonth in 1..12 && cachedYear > 0) {
                    return@withContext HijriDateDisplay(cachedDay, cachedMonth, cachedYear, "أم القرى (UAQ) — محفوظ")
                }
            }
            try {
                val url = URL("https://api.aladhan.com/v1/gToH/${adjustedDate.format(dateFormatter)}?calendarMethod=UAQ")
                val connection = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 7000
                    readTimeout = 7000
                    setRequestProperty("Accept", "application/json")
                }
                val response = try {
                    if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                        throw IllegalStateException("Hijri calendar service returned HTTP ${connection.responseCode}")
                    }
                    connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                } finally {
                    connection.disconnect()
                }
                val hijri = JSONObject(response).getJSONObject("data").getJSONObject("hijri")
                val result = HijriDateDisplay(
                    day = hijri.getString("day").toInt(),
                    month = hijri.getJSONObject("month").getInt("number"),
                    year = hijri.getString("year").toInt(),
                    sourceLabel = "أم القرى (UAQ) — محدث عبر الإنترنت"
                )
                preferences.edit().putString(CACHE_GREGORIAN_DATE, key)
                    .putInt(CACHE_DAY, result.day).putInt(CACHE_MONTH, result.month)
                    .putInt(CACHE_YEAR, result.year).apply()
                result
            } catch (_: Exception) {
                if (preferences.getString(CACHE_GREGORIAN_DATE, null) == key) {
                    val day = preferences.getInt(CACHE_DAY, 0)
                    val month = preferences.getInt(CACHE_MONTH, 0)
                    val year = preferences.getInt(CACHE_YEAR, 0)
                    if (day in 1..30 && month in 1..12 && year > 0) {
                        return@withContext HijriDateDisplay(day, month, year, "آخر تاريخ أم القرى محفوظ")
                    }
                }
                val fallback = HijrahDate.from(adjustedDate)
                HijriDateDisplay(
                    day = fallback.get(java.time.temporal.ChronoField.DAY_OF_MONTH),
                    month = fallback.get(java.time.temporal.ChronoField.MONTH_OF_YEAR),
                    year = fallback.get(java.time.temporal.ChronoField.YEAR),
                    sourceLabel = "تقويم الجهاز الاحتياطي — غير متصل"
                )
            }
        }
}
