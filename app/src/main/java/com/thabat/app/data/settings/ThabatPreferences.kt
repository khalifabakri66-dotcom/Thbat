package com.thabat.app.data.settings

import android.content.Context

data class ThabatPreferences(
    val asrRuleId: String = "SHAFI",
    val prayerAdjustments: Map<String, Int> = emptyMap(),
    val manualPrayerTimes: Map<String, String> = emptyMap(),
    val enabledAdhanPrayerIds: Set<String> = setOf("FAJR", "DHUHR", "ASR", "MAGHRIB", "ISHA"),
    val prayerAlertsEnabled: Boolean = true,
    val fullAdhanEnabled: Boolean = true,
    val fullScreenAdhanEnabled: Boolean = true,
    val persistentNotificationEnabled: Boolean = false,
    val islamicEventsEnabled: Boolean = true,
    val birthdayMonth: Int = 0,
    val birthdayDay: Int = 0,
    val birthdayYear: Int = 0,
    val birthdayReminderEnabled: Boolean = false,
    val hijriOffsetDays: Int = 0,
    val themeMode: String = "SYSTEM",
    val fontSizeSp: Int = 14,
    val fontFamily: String = "KUFI",
    val automaticLocationEnabled: Boolean = false,
    val manualLatitude: Double? = null,
    val manualLongitude: Double? = null
)

object ThabatPreferencesStore {
    private const val FILE = "thabat_local_settings_v2"

    fun load(context: Context): ThabatPreferences {
        val p = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        if (!p.getBoolean("kufi_default_migrated", false)) {
            val editor = p.edit().putBoolean("kufi_default_migrated", true)
            if (p.getString("font_family", null) == "NASKH") editor.putString("font_family", "KUFI")
            editor.apply()
        }
        if (!p.getBoolean("font_default_14_migrated", false)) {
            val editor = p.edit().putBoolean("font_default_14_migrated", true)
            if (p.getInt("font_size_sp", 16) == 16) editor.putInt("font_size_sp", 14)
            editor.apply()
        }
        val enabled = p.getStringSet("adhan_enabled", null)?.toSet()
            ?: ThabatPreferences().enabledAdhanPrayerIds
        val manualTimes = listOf("FAJR", "DHUHR", "ASR", "MAGHRIB", "ISHA")
            .mapNotNull { id -> p.getString("manual_time_$id", null)?.let { id to it } }.toMap()
        return ThabatPreferences(
            asrRuleId = p.getString("asr_rule", "SHAFI") ?: "SHAFI",
            manualPrayerTimes = manualTimes,
            enabledAdhanPrayerIds = enabled,
            prayerAlertsEnabled = p.getBoolean("prayer_alerts", true),
            fullAdhanEnabled = p.getBoolean("full_adhan", true),
            fullScreenAdhanEnabled = p.getBoolean("full_screen_adhan", true),
            persistentNotificationEnabled = p.getBoolean("persistent_notification", false),
            islamicEventsEnabled = p.getBoolean("islamic_events", true),
            birthdayMonth = p.getInt("birthday_month", 0),
            birthdayDay = p.getInt("birthday_day", 0),
            birthdayYear = p.getInt("birthday_year", 0),
            birthdayReminderEnabled = p.getBoolean("birthday_reminder", false),
            hijriOffsetDays = p.getInt("hijri_offset", 0).coerceIn(-2, 2),
            themeMode = p.getString("theme_mode", "SYSTEM") ?: "SYSTEM",
            fontSizeSp = p.getInt("font_size_sp", 14).coerceIn(12, 24),
            fontFamily = p.getString("font_family", "KUFI") ?: "KUFI",
            automaticLocationEnabled = p.getBoolean("automatic_location", false),
            manualLatitude = if (p.contains("manual_latitude")) p.getString("manual_latitude", null)?.toDoubleOrNull() else null,
            manualLongitude = if (p.contains("manual_longitude")) p.getString("manual_longitude", null)?.toDoubleOrNull() else null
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
            .putInt("birthday_year", value.birthdayYear)
            .putBoolean("birthday_reminder", value.birthdayReminderEnabled)
            .putInt("hijri_offset", value.hijriOffsetDays.coerceIn(-2, 2))
            .putString("theme_mode", value.themeMode)
            .putInt("font_size_sp", value.fontSizeSp.coerceIn(12, 24))
            .putString("font_family", value.fontFamily)
            .putBoolean("automatic_location", value.automaticLocationEnabled)
        if (value.manualLatitude == null) editor.remove("manual_latitude") else editor.putString("manual_latitude", value.manualLatitude.toString())
        if (value.manualLongitude == null) editor.remove("manual_longitude") else editor.putString("manual_longitude", value.manualLongitude.toString())
        listOf("FAJR", "DHUHR", "ASR", "MAGHRIB", "ISHA").forEach { id ->
            value.manualPrayerTimes[id]?.let { editor.putString("manual_time_$id", it) }
                ?: editor.remove("manual_time_$id")
            editor.remove("adjust_$id")
        }
        editor.apply()
    }

    fun selectedCityId(context: Context): String =
        context.getSharedPreferences("thabat_local_settings", Context.MODE_PRIVATE)
            .getString("selected_city_id", "SD15-HASAHISA") ?: "SD15-HASAHISA"
}
