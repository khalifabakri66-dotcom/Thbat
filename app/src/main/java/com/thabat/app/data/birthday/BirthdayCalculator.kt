package com.thabat.app.data.birthday

import java.time.LocalDate
import java.time.MonthDay
import java.time.temporal.ChronoUnit
import java.time.chrono.HijrahDate

data class BirthdayCountdown(val nextDate: LocalDate, val daysRemaining: Long)

object BirthdayCalculator {
    fun next(month: Int, day: Int, today: LocalDate): BirthdayCountdown? {
        val monthDay = runCatching { MonthDay.of(month, day) }.getOrNull() ?: return null
        val next = (0..8).asSequence()
            .mapNotNull { offset ->
                val year = today.year + offset
                runCatching { LocalDate.of(year, month, day) }.getOrNull()
            }
            .firstOrNull { !it.isBefore(today) } ?: return null
        return BirthdayCountdown(next, ChronoUnit.DAYS.between(today, next))
    }
    
    fun hijriLabel(date: LocalDate): String {
        val hijri = HijrahDate.from(date)
        val day = hijri.get(java.time.temporal.ChronoField.DAY_OF_MONTH)
        val month = hijri.get(java.time.temporal.ChronoField.MONTH_OF_YEAR)
        val year = hijri.get(java.time.temporal.ChronoField.YEAR)
        return "$day/$month/$year هـ"
    }

    /** Converts the supplied Gregorian birth date to Hijri, then finds its next Hijri anniversary. */
    fun nextHijri(gregorianYear: Int, month: Int, day: Int, today: LocalDate): BirthdayCountdown? {
        val birthDate = runCatching { LocalDate.of(gregorianYear, month, day) }.getOrNull() ?: return null
        val hijriBirth = runCatching { HijrahDate.from(birthDate) }.getOrNull() ?: return null
        val hijriMonth = hijriBirth.get(java.time.temporal.ChronoField.MONTH_OF_YEAR)
        val hijriDay = hijriBirth.get(java.time.temporal.ChronoField.DAY_OF_MONTH)
        val currentHijriYear = HijrahDate.from(today).get(java.time.temporal.ChronoField.YEAR)
        val next = (0..5).asSequence().mapNotNull { offset ->
            runCatching { LocalDate.from(HijrahDate.of(currentHijriYear + offset, hijriMonth, hijriDay)) }.getOrNull()
        }.firstOrNull { !it.isBefore(today) } ?: return null
        return BirthdayCountdown(next, ChronoUnit.DAYS.between(today, next))
    }
}
