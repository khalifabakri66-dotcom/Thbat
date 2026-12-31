package com.thabat.app.domain.model

import java.time.MonthDay

/**
 * Optional local-only birthday value.
 * MonthDay preserves February 29 without inventing a non-leap-year substitution rule.
 */
data class UserBirthday(
    val monthDay: MonthDay,
    val remindersEnabled: Boolean
)
