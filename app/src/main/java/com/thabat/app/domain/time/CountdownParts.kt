package com.thabat.app.domain.time

import java.time.Duration
import java.time.Instant

data class CountdownParts(
    val days: Long,
    val hours: Long,
    val minutes: Long,
    val seconds: Long
)

object CountdownCalculator {
    fun between(now: Instant, target: Instant): CountdownParts {
        val totalSeconds = Duration.between(now, target).seconds.coerceAtLeast(0)
        return CountdownParts(
            days = totalSeconds / 86_400,
            hours = (totalSeconds % 86_400) / 3_600,
            minutes = (totalSeconds % 3_600) / 60,
            seconds = totalSeconds % 60
        )
    }
}
