package com.thabat.app

import com.thabat.app.data.City
import com.thabat.app.data.prayer.PrayerEngine
import com.thabat.app.data.prayer.PrayerName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class PrayerEngineTest {
    private val city = City("الحصاحيصا", 14.7526, 33.2984)
    private val engine = PrayerEngine()

    @Test fun calculatesSixDailyMarkersInOrder() {
        val result = engine.calculate(LocalDate.of(2027, 1, 1), city)
        assertEquals(6, result.size)
        assertEquals(
            listOf(PrayerName.FAJR, PrayerName.SUNRISE, PrayerName.DHUHR, PrayerName.ASR, PrayerName.MAGHRIB, PrayerName.ISHA),
            result.map { it.name }
        )
        assertTrue(result.zipWithNext().all { (a, b) -> a.dateTime.isBefore(b.dateTime) })
    }

    @Test fun nextPrayerSkipsSunrise() {
        val now = ZonedDateTime.of(2027, 1, 1, 5, 30, 0, 0, ZoneId.of("Africa/Khartoum"))
        val next = engine.nextPrayer(now, city)
        assertTrue(next.name != PrayerName.SUNRISE)
        assertTrue(next.dateTime.isAfter(now.toLocalDateTime()))
    }

    @Test fun religiousDateAdvancesAtMaghrib() {
        val maghrib = engine.calculate(LocalDate.of(2027, 1, 1), city)
            .first { it.name == PrayerName.MAGHRIB }.dateTime
        val before = ZonedDateTime.of(maghrib.minusMinutes(1), ZoneId.of("Africa/Khartoum"))
        val after = ZonedDateTime.of(maghrib.plusMinutes(1), ZoneId.of("Africa/Khartoum"))
        assertEquals(LocalDate.of(2027, 1, 1), engine.religiousDateTime(before, city).toLocalDate())
        assertEquals(LocalDate.of(2027, 1, 2), engine.religiousDateTime(after, city).toLocalDate())
    }
}
