package com.thabat.app.data.prayer

import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.Madhab
import com.batoulapps.adhan.PrayerTimes
import com.batoulapps.adhan.data.DateComponents
import com.thabat.app.data.City
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Offline prayer-time engine based on Muslim World League parameters.
 * Asr is fixed to Shafi'i as agreed for the rebuilt application.
 */
data class PrayerMoment(val name: PrayerName, val dateTime: LocalDateTime)

enum class PrayerName(val arabic: String, val isObligatory: Boolean = true) {
    FAJR("الفجر"),
    SUNRISE("الشروق", false),
    DHUHR("الظهر"),
    ASR("العصر"),
    MAGHRIB("المغرب"),
    ISHA("العشاء")
}

class PrayerEngine(
    private val zoneId: ZoneId = ZoneId.of("Africa/Khartoum")
) {
    fun calculate(date: LocalDate, city: City): List<PrayerMoment> {
        val coordinates = Coordinates(city.latitude, city.longitude)
        val parameters = CalculationMethod.MUSLIM_WORLD_LEAGUE.getParameters().apply {
            madhab = Madhab.SHAFI
        }
        val components = DateComponents(date.year, date.monthValue, date.dayOfMonth)
        val calculated = PrayerTimes(coordinates, components, parameters)

        fun local(value: java.util.Date): LocalDateTime =
            value.toInstant().atZone(zoneId).toLocalDateTime()

        return listOf(
            PrayerMoment(PrayerName.FAJR, local(calculated.fajr)),
            PrayerMoment(PrayerName.SUNRISE, local(calculated.sunrise)),
            PrayerMoment(PrayerName.DHUHR, local(calculated.dhuhr)),
            PrayerMoment(PrayerName.ASR, local(calculated.asr)),
            PrayerMoment(PrayerName.MAGHRIB, local(calculated.maghrib)),
            PrayerMoment(PrayerName.ISHA, local(calculated.isha))
        )
    }

    fun nextPrayer(now: ZonedDateTime, city: City): PrayerMoment {
        val localNow = now.withZoneSameInstant(zoneId).toLocalDateTime()
        val today = calculate(localNow.toLocalDate(), city)
        today.firstOrNull { it.name.isObligatory && it.dateTime.isAfter(localNow) }?.let { return it }

        return calculate(localNow.toLocalDate().plusDays(1), city)
            .first { it.name == PrayerName.FAJR }
    }

    fun previousPrayer(now: ZonedDateTime, city: City): PrayerMoment {
        val localNow = now.withZoneSameInstant(zoneId).toLocalDateTime()
        val today = calculate(localNow.toLocalDate(), city)
        today.lastOrNull { it.name.isObligatory && it.dateTime <= localNow }?.let { return it }
        return calculate(localNow.toLocalDate().minusDays(1), city).last { it.name == PrayerName.ISHA }
    }

    fun religiousDateTime(now: ZonedDateTime, city: City): LocalDateTime {
        val localNow = now.withZoneSameInstant(zoneId).toLocalDateTime()
        val maghrib = calculate(localNow.toLocalDate(), city)
            .first { it.name == PrayerName.MAGHRIB }.dateTime
        return if (!localNow.isBefore(maghrib)) localNow.plusDays(1) else localNow
    }
}
