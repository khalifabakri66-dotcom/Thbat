package com.thabat.app.domain.model

import java.time.LocalDateTime

enum class PrayerName(val arabicName: String) {
    FAJR("الفجر"),
    SUNRISE("الشروق"),
    DHUHR("الظهر"),
    ASR("العصر"),
    MAGHRIB("المغرب"),
    ISHA("العشاء")
}

data class PrayerTime(
    val prayer: PrayerName,
    val dateTime: LocalDateTime
)

data class DailyPrayerSchedule(
    val date: java.time.LocalDate,
    val times: List<PrayerTime>,
    val calculationMethodId: String?,
    val sourceDescription: String?
) {
    init {
        require(times.map { it.prayer }.distinct().size == times.size) {
            "Prayer names in a daily schedule must be unique."
        }
    }
}
