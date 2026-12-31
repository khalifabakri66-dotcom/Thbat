package com.thabat.app

import com.thabat.app.data.birthday.BirthdayCalculator
import com.thabat.app.data.calendar.UpcomingIslamicEvent
import com.thabat.app.data.location.CityCatalogValidator
import com.thabat.app.data.prayer.PrayerTimesCalculator
import com.thabat.app.domain.model.DefaultLocation
import com.thabat.app.domain.time.CountdownCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class CoreLogicTest {
    @Test fun sudanCatalogContainsExpectedCoverage() {
        assertTrue(CityCatalogValidator.validate().isEmpty())
    }

    @Test fun defaultCityIsHasahisaInGezira() {
        assertEquals("الحصاحيصا", DefaultLocation.alHasahisa.cityName)
        assertEquals("ولاية الجزيرة", DefaultLocation.alHasahisa.stateName)
        assertEquals("Africa/Khartoum", DefaultLocation.alHasahisa.timeZoneId)
    }

    @Test fun prayerCalculatorReturnsAllSixDailyTimes() {
        val result = PrayerTimesCalculator().calculate(LocalDate.of(2026, 12, 31), DefaultLocation.alHasahisa)
        assertEquals(6, result.times.size)
        assertEquals("MUSLIM_WORLD_LEAGUE", result.calculationMethodId)
        assertTrue(result.times.zipWithNext().all { (a, b) -> !a.dateTime.isAfter(b.dateTime) })
    }

    @Test fun birthdayLeapDaySkipsNonLeapYears() {
        val result = BirthdayCalculator.next(2, 29, LocalDate.of(2025, 3, 1))
        assertEquals(LocalDate.of(2028, 2, 29), result?.nextDate)
    }

    @Test fun nextIslamicEventIsInTheFuture() {
        val today = LocalDate.of(2026, 12, 31)
        val event = UpcomingIslamicEvent.next(today)
        assertTrue(event != null && event.date.isAfter(today))
    }

    @Test fun countdownNeverReturnsNegativeParts() {
        val parts = CountdownCalculator.between(Instant.parse("2026-12-31T12:00:00Z"), Instant.parse("2026-12-31T11:00:00Z"))
        assertEquals(0L, parts.days)
        assertEquals(0L, parts.hours)
        assertEquals(0L, parts.minutes)
        assertEquals(0L, parts.seconds)
    }
}
