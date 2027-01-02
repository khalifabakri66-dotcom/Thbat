package com.quran.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.quranDataStore: DataStore<Preferences> by preferencesDataStore(name = "quran_user_preferences")

data class QuranUserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val interfaceLanguage: String = "ar",
    val showTafsirByDefault: Boolean = false,
    val showMediaNotification: Boolean = true,
    val preferredRiwaya: String = "hafs",
    val preferredReciter: String = "husary"
)

enum class ThemeMode { SYSTEM, LIGHT, DARK }

class UserPreferencesRepository(context: Context) {
    private val dataStore = context.applicationContext.quranDataStore

    val preferences: Flow<QuranUserPreferences> = dataStore.data.map { values ->
        QuranUserPreferences(
            themeMode = values[Keys.THEME_MODE]?.let { stored ->
                ThemeMode.entries.firstOrNull { it.name == stored }
            } ?: ThemeMode.SYSTEM,
            interfaceLanguage = values[Keys.LANGUAGE] ?: "ar",
            showTafsirByDefault = values[Keys.SHOW_TAFSIR] ?: false,
            showMediaNotification = values[Keys.SHOW_MEDIA_NOTIFICATION] ?: true,
            preferredRiwaya = values[Keys.PREFERRED_RIWAYA] ?: "hafs",
            preferredReciter = values[Keys.PREFERRED_RECITER] ?: "husary"
        )
    }

    suspend fun setThemeMode(value: ThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = value.name }
    }

    suspend fun setInterfaceLanguage(value: String) {
        dataStore.edit { it[Keys.LANGUAGE] = value }
    }

    suspend fun setShowTafsirByDefault(value: Boolean) {
        dataStore.edit { it[Keys.SHOW_TAFSIR] = value }
    }

    suspend fun setShowMediaNotification(value: Boolean) {
        dataStore.edit { it[Keys.SHOW_MEDIA_NOTIFICATION] = value }
    }

    suspend fun setPreferredRiwaya(value: String) {
        dataStore.edit { it[Keys.PREFERRED_RIWAYA] = value }
    }

    suspend fun setPreferredReciter(value: String) {
        dataStore.edit { it[Keys.PREFERRED_RECITER] = value }
    }

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE = stringPreferencesKey("interface_language")
        val SHOW_TAFSIR = booleanPreferencesKey("show_tafsir_by_default")
        val SHOW_MEDIA_NOTIFICATION = booleanPreferencesKey("show_media_notification")
        val PREFERRED_RIWAYA = stringPreferencesKey("preferred_riwaya")
        val PREFERRED_RECITER = stringPreferencesKey("preferred_reciter")
    }
}
