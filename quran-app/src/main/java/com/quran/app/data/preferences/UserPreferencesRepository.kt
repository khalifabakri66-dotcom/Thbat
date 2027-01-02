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
    val preferredReciter: String = "husary",
    val preferredTafsir: String = "ar.muyassar",
    val preferredTafsirName: String = "التفسير الميسّر",
    val hasCompletedRiwayaSelection: Boolean = false,
    val hasCompletedReciterSelection: Boolean = false,
    val hasCompletedTafsirSelection: Boolean = false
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
            preferredReciter = values[Keys.PREFERRED_RECITER] ?: "husary",
            preferredTafsir = values[Keys.PREFERRED_TAFSIR] ?: "ar.muyassar",
            preferredTafsirName = values[Keys.PREFERRED_TAFSIR_NAME] ?: "التفسير الميسّر",
            hasCompletedRiwayaSelection = values[Keys.RIWAYA_SELECTION_COMPLETED] ?: false,
            hasCompletedReciterSelection = values[Keys.RECITER_SELECTION_COMPLETED] ?: false,
            hasCompletedTafsirSelection = values[Keys.TAFSIR_SELECTION_COMPLETED] ?: false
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

    suspend fun setPreferredTafsir(identifier: String, displayName: String) {
        require(identifier.matches(Regex("[A-Za-z0-9._-]{1,80}")))
        require(displayName.isNotBlank() && displayName.length <= 160)
        dataStore.edit {
            it[Keys.PREFERRED_TAFSIR] = identifier
            it[Keys.PREFERRED_TAFSIR_NAME] = displayName
        }
    }

    suspend fun setRiwayaSelectionCompleted(completed: Boolean) {
        dataStore.edit { it[Keys.RIWAYA_SELECTION_COMPLETED] = completed }
    }

    suspend fun setReciterSelectionCompleted(completed: Boolean) {
        dataStore.edit { it[Keys.RECITER_SELECTION_COMPLETED] = completed }
    }

    suspend fun setTafsirSelectionCompleted(completed: Boolean) {
        dataStore.edit { it[Keys.TAFSIR_SELECTION_COMPLETED] = completed }
    }

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE = stringPreferencesKey("interface_language")
        val SHOW_TAFSIR = booleanPreferencesKey("show_tafsir_by_default")
        val SHOW_MEDIA_NOTIFICATION = booleanPreferencesKey("show_media_notification")
        val PREFERRED_RIWAYA = stringPreferencesKey("preferred_riwaya")
        val PREFERRED_RECITER = stringPreferencesKey("preferred_reciter")
        val PREFERRED_TAFSIR = stringPreferencesKey("preferred_tafsir")
        val PREFERRED_TAFSIR_NAME = stringPreferencesKey("preferred_tafsir_name")
        val RIWAYA_SELECTION_COMPLETED = booleanPreferencesKey("riwaya_selection_completed")
        val RECITER_SELECTION_COMPLETED = booleanPreferencesKey("reciter_selection_completed")
        val TAFSIR_SELECTION_COMPLETED = booleanPreferencesKey("tafsir_selection_completed")
    }
}
