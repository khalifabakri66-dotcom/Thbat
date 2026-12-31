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
        assertEquals(14.73972, DefaultLocation.alHasahisa.latitude, 0.00001)
        assertEquals(33.29417, DefaultLocation.alHasahisa.longitude, 0.00001)
    }

    @Test fun majorCityCoordinatesMatchPublishedGeographicReferences() {
        val anchors = mapOf(
            "SD01-KHARTOUM" to (15.5881 to 32.5342),
            "SD02-FASHER" to (13.6164 to 25.3564),
            "SD02-KUTUM" to (14.21084 to 24.64958),
            "SD02-MELLIT" to (14.1394 to 25.5504),
            "SD03-NYALA" to (12.0489 to 24.8806),
            "SD03-TULUS" to (11.09318 to 24.53069),
            "SD03-BURAM" to (10.85826 to 25.15921),
            "SD04-GENEINA" to (13.4428 to 22.4489),
            "SD05-ED_DAEIN" to (11.4672 to 26.1317),
            "SD06-ZALINGEI" to (12.9092 to 23.4706),
            "SD07-KADUGLI" to (11.0111 to 29.7183),
            "SD07-ABU_JUBEIHA" to (11.4562 to 31.2285),
            "SD08-DAMAZIN" to (11.8014 to 34.3567),
            "SD09-KOSTI" to (13.1667 to 32.6667),
            "SD10-PORT_SUDAN" to (19.6156 to 37.2031),
            "SD10-HAYA" to (18.33295 to 36.38602),
            "SD11-KASSALA" to (15.4586 to 36.3897),
            "SD12-GEDAREF" to (14.0358 to 35.3844),
            "SD13-OBEID" to (13.1819 to 30.2219),
            "SD14-SINGA" to (13.1483 to 33.9311),
            "SD15-WAD_MADANI" to (14.3922 to 33.5281),
            "SD16-ATBARA" to (17.7 to 33.9667),
            "SD17-DONGOLA" to (19.1817 to 30.4769),
            "SD17-WADI_HALFA" to (21.7833 to 31.3667),
            "SD18-AL_FULA" to (11.7119 to 28.345)
        )
        anchors.forEach { (id, expected) ->
            val actual = com.thabat.app.data.location.SudanCityCatalog.cities.first { it.id == id }
            assertTrue("$id latitude mismatch", kotlin.math.abs(actual.latitude - expected.first) < 0.06)
            assertTrue("$id longitude mismatch", kotlin.math.abs(actual.longitude - expected.second) < 0.06)
        }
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
