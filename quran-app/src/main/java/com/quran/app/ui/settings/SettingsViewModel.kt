package com.quran.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quran.app.data.preferences.QuranUserPreferences
import com.quran.app.data.preferences.ThemeMode
import com.quran.app.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val repository: UserPreferencesRepository
) : ViewModel() {
    val preferences: StateFlow<QuranUserPreferences> = repository.preferences.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = QuranUserPreferences()
    )

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch {
        repository.setThemeMode(mode)
    }

    fun setInterfaceLanguage(language: String) = viewModelScope.launch {
        repository.setInterfaceLanguage(language)
    }

    fun setShowTafsirByDefault(show: Boolean) = viewModelScope.launch {
        repository.setShowTafsirByDefault(show)
    }

    fun setShowMediaNotification(show: Boolean) = viewModelScope.launch {
        repository.setShowMediaNotification(show)
    }
}
