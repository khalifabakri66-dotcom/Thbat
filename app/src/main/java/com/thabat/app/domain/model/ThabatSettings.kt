package com.thabat.app.domain.model

data class ThabatSettings(
    val automaticLocationEnabled: Boolean = false,
    val selectedCityId: String = "SD15-HASAHISA",
    val manualLocationLabel: String? = "الحصاحيصا، ولاية الجزيرة",
    val prayerCalculationMethodId: String = "MUSLIM_WORLD_LEAGUE",
    val asrCalculationRuleId: String? = null,
    val prayerMinuteAdjustments: Map<String, Int> = emptyMap(),
    val enabledAdhanPrayerIds: Set<String> = setOf("FAJR", "DHUHR", "ASR", "MAGHRIB", "ISHA"),
    val adhanAudioId: String = "HARAMAIN_MAKKAH",
    val fullAdhanEnabled: Boolean = true,
    val persistentNotificationEnabled: Boolean = true,
    val prayerAlertsEnabled: Boolean = true,
    val fullScreenAdhanEnabled: Boolean = true,
    val hijriDateOffsetDays: Int = 0,
    val islamicEventsEnabled: Boolean = true,
    val birthday: UserBirthday? = null,
    val birthdayCounterEnabled: Boolean = true
)
