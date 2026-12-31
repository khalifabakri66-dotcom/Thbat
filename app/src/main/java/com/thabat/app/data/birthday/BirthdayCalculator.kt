package com.thabat.app.data.birthday

import java.time.LocalDate
import java.time.MonthDay
import java.time.temporal.ChronoUnit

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
}
