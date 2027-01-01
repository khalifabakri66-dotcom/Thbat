package com.thabat.app.data.calendar

import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField

data class UpcomingIslamicEvent(val name: String, val date: LocalDate, val hijriLabel: String) {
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
        fun next(today: LocalDate): UpcomingIslamicEvent? {
            val year = HijrahDate.from(today).get(ChronoField.YEAR)
            return (year..year + 2).flatMap { y ->
                events.mapNotNull { (name, month, day) ->
                    runCatching {
                        val d = LocalDate.from(HijrahDate.of(y, month, day))
                        if (d.isAfter(today)) UpcomingIslamicEvent(name, d, "$day/$month/$y هـ") else null
                    }.getOrNull()
                }
            }.minByOrNull { it.date }
        }
    }
}
