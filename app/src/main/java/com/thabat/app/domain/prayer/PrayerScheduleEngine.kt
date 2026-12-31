package com.thabat.app.domain.prayer

import com.thabat.app.data.prayer.PrayerTimesCalculator
import com.thabat.app.domain.model.CityLocation
import com.thabat.app.domain.model.PrayerName
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

data class NextPrayer(val name: PrayerName, val at: ZonedDateTime, val remaining: Duration)

class PrayerScheduleEngine(private val calculator: PrayerTimesCalculator = PrayerTimesCalculator()) {
    fun nextPrayer(now: Instant, location: CityLocation, asrRuleId: String? = null, adjustments: Map<String, Int> = emptyMap()): NextPrayer {
        val zone = ZoneId.of(location.timeZoneId)
        val localNow = now.atZone(zone)
        val today = calculator.calculate(localNow.toLocalDate(), location, asrRuleId, adjustments)
        val upcoming = today.times
            .filter { it.prayer != PrayerName.SUNRISE }
            .map { it.prayer to it.dateTime.atZone(zone) }
            .firstOrNull { (_, time) -> time.toInstant().isAfter(now) }
        val candidate = upcoming ?: run {
            val tomorrow = calculator.calculate(localNow.toLocalDate().plusDays(1), location, asrRuleId, adjustments)
            val fajr = tomorrow.times.first { it.prayer == PrayerName.FAJR }
            PrayerName.FAJR to fajr.dateTime.atZone(zone)
        }
        val remaining = Duration.between(now, candidate.second.toInstant()).let { if (it.isNegative) Duration.ZERO else it }
        return NextPrayer(candidate.first, candidate.second, remaining)
    }
    fun scheduleFor(date: LocalDate, location: CityLocation, asrRuleId: String? = null, adjustments: Map<String, Int> = emptyMap()) =
        calculator.calculate(date, location, asrRuleId, adjustments)
}
