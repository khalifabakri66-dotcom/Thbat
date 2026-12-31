package com.thabat.app.domain.model

data class ThabatSettings(
    val automaticLocationEnabled: Boolean = false,
    val manualLocationLabel: String? = null,
    val prayerCalculationMethodId: String? = null,
    val asrCalculationRuleId: String? = null,
    val prayerMinuteAdjustments: Map<String, Int> = emptyMap(),
    val enabledAdhanPrayerIds: Set<String> = emptySet(),
    val adhanAudioId: String? = null,
    val fullAdhanEnabled: Boolean = true,
    val persistentNotificationEnabled: Boolean = true,
    val prayerAlertsEnabled: Boolean = true,
    val fullScreenAdhanEnabled: Boolean = true,
    val hijriDateOffsetDays: Int = 0,
    val islamicEventsEnabled: Boolean = true,
    val birthday: UserBirthday? = null,
    val birthdayCounterEnabled: Boolean = true
)
