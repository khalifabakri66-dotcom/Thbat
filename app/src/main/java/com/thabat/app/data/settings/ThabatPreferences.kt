package com.thabat.app.data.settings

import android.content.Context

data class ThabatPreferences(
    val asrRuleId: String = "SHAFI",
    val prayerAdjustments: Map<String, Int> = emptyMap(),
    val enabledAdhanPrayerIds: Set<String> = setOf("FAJR", "DHUHR", "ASR", "MAGHRIB", "ISHA"),
    val prayerAlertsEnabled: Boolean = true,
    val fullAdhanEnabled: Boolean = true,
    val fullScreenAdhanEnabled: Boolean = true,
    val persistentNotificationEnabled: Boolean = true,
    val islamicEventsEnabled: Boolean = true,
    val birthdayMonth: Int = 0,
    val birthdayDay: Int = 0,
    val birthdayReminderEnabled: Boolean = false,
    val hijriOffsetDays: Int = 0
)

object ThabatPreferencesStore {
    private const val FILE = "thabat_local_settings_v2"

    fun load(context: Context): ThabatPreferences {
        val p = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        val adjustments = listOf("FAJR", "DHUHR", "ASR", "MAGHRIB", "ISHA")
            .mapNotNull { id -> if (p.contains("adjust_$id")) id to p.getInt("adjust_$id", 0) else null }
            .toMap()
        val enabled = p.getStringSet("adhan_enabled", null)
            ?.toSet() ?: ThabatPreferences().enabledAdhanPrayerIds
        return ThabatPreferences(
            asrRuleId = p.getString("asr_rule", "SHAFI") ?: "SHAFI",
            prayerAdjustments = adjustments,
            enabledAdhanPrayerIds = enabled,
            prayerAlertsEnabled = p.getBoolean("prayer_alerts", true),
            fullAdhanEnabled = p.getBoolean("full_adhan", true),
            fullScreenAdhanEnabled = p.getBoolean("full_screen_adhan", true),
            persistentNotificationEnabled = p.getBoolean("persistent_notification", true),
            islamicEventsEnabled = p.getBoolean("islamic_events", true),
            birthdayMonth = p.getInt("birthday_month", 0),
            birthdayDay = p.getInt("birthday_day", 0),
            birthdayReminderEnabled = p.getBoolean("birthday_reminder", false),
            hijriOffsetDays = p.getInt("hijri_offset", 0).coerceIn(-2, 2)
        )
    }

    fun save(context: Context, value: ThabatPreferences) {
        val editor = context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit()
            .putString("asr_rule", value.asrRuleId)
            .putStringSet("adhan_enabled", value.enabledAdhanPrayerIds)
            .putBoolean("prayer_alerts", value.prayerAlertsEnabled)
            .putBoolean("full_adhan", value.fullAdhanEnabled)
            .putBoolean("full_screen_adhan", value.fullScreenAdhanEnabled)
            .putBoolean("persistent_notification", value.persistentNotificationEnabled)
            .putBoolean("islamic_events", value.islamicEventsEnabled)
            .putInt("birthday_month", value.birthdayMonth)
            .putInt("birthday_day", value.birthdayDay)
            .putBoolean("birthday_reminder", value.birthdayReminderEnabled)
            .putInt("hijri_offset", value.hijriOffsetDays.coerceIn(-2, 2))
        listOf("FAJR", "DHUHR", "ASR", "MAGHRIB", "ISHA").forEach { id ->
            editor.putInt("adjust_$id", value.prayerAdjustments[id] ?: 0)
        }
        editor.apply()
    }

    fun selectedCityId(context: Context): String =
        context.getSharedPreferences("thabat_local_settings", Context.MODE_PRIVATE)
            .getString("selected_city_id", "SD15-HASAHISA") ?: "SD15-HASAHISA"
}
