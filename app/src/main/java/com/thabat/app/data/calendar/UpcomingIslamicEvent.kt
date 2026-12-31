package com.thabat.app.data.calendar

import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField

data class UpcomingIslamicEvent(
    val name: String,
    val date: LocalDate,
    val hijriLabel: String
) {
    companion object {
        private val events = listOf(
            Triple("رأس السنة الهجرية", 1, 1),
            Triple("عاشوراء", 1, 10),
            Triple("المولد النبوي", 3, 12),
            Triple("الإسراء والمعراج", 7, 27),
            Triple("دخول رمضان", 9, 1),
            Triple("عيد الفطر", 10, 1),
            Triple("يوم عرفة", 12, 9),
            Triple("عيد الأضحى", 12, 10)
        )

        fun next(today: LocalDate, offsetDays: Int = 0): UpcomingIslamicEvent? {
            val adjustedToday = today.plusDays(offsetDays.toLong())
            val currentYear = HijrahDate.from(adjustedToday).get(ChronoField.YEAR)
            return (currentYear..currentYear + 2)
                .flatMap { year ->
                    events.mapNotNull { (name, month, day) ->
                        runCatching {
                            val hijri = HijrahDate.of(year, month, day)
                            val date = LocalDate.from(hijri)
                            if (date.isAfter(adjustedToday)) {
                                UpcomingIslamicEvent(name, date, "$day/$month/$year هـ")
                            } else null
                        }.getOrNull()
                    }
                }
                .minByOrNull { it.date }
        }
    }
}
