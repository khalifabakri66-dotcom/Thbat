package com.thabat.app.data.prayer

import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.data.DateComponents
import com.batoulapps.adhan.Madhab
import com.batoulapps.adhan.PrayerTimes
import com.thabat.app.domain.model.CityLocation
import com.thabat.app.domain.model.DailyPrayerSchedule
import com.thabat.app.domain.model.PrayerName
import com.thabat.app.domain.model.PrayerTime
import java.time.LocalDate
import java.time.ZoneId

/**
 * Offline astronomical prayer-time calculation.
 * Muslim World League: Fajr 18°, Isha 17°.
 */
class PrayerTimesCalculator {

    fun calculate(
        date: LocalDate,
        location: CityLocation,
        asrRuleId: String? = null,
        adjustments: Map<String, Int> = emptyMap()
    ): DailyPrayerSchedule {
        val coordinates = Coordinates(location.latitude, location.longitude)
        val parameters = CalculationMethod.MUSLIM_WORLD_LEAGUE.getParameters()
        parameters.madhab = if (asrRuleId == "HANAFI") Madhab.HANAFI else Madhab.SHAFI
        parameters.adjustments.fajr = adjustments["FAJR"] ?: 0
        parameters.adjustments.dhuhr = adjustments["DHUHR"] ?: 0
        parameters.adjustments.asr = adjustments["ASR"] ?: 0
        parameters.adjustments.maghrib = adjustments["MAGHRIB"] ?: 0
        parameters.adjustments.isha = adjustments["ISHA"] ?: 0

        val components = DateComponents(date.year, date.monthValue, date.dayOfMonth)
        val calculated = PrayerTimes(coordinates, components, parameters)
        val zone = ZoneId.of(location.timeZoneId)

        fun localTime(value: java.util.Date) =
            value.toInstant().atZone(zone).toLocalDateTime()

        val times = listOf(
            PrayerTime(PrayerName.FAJR, localTime(calculated.fajr)),
            PrayerTime(PrayerName.SUNRISE, localTime(calculated.sunrise)),
            PrayerTime(PrayerName.DHUHR, localTime(calculated.dhuhr)),
            PrayerTime(PrayerName.ASR, localTime(calculated.asr)),
            PrayerTime(PrayerName.MAGHRIB, localTime(calculated.maghrib)),
            PrayerTime(PrayerName.ISHA, localTime(calculated.isha))
        )

        return DailyPrayerSchedule(
            date = date,
            times = times,
            calculationMethodId = "MUSLIM_WORLD_LEAGUE",
            sourceDescription = "حساب فلكي محلي — رابطة العالم الإسلامي"
        )
    }
}
