package com.quran.app.ui.online

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.quran.app.data.remote.AlQuranCloudTafsirRepository
import com.quran.app.domain.model.VerseTafsir
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class TafsirUiState(
    val surahNumber: Int? = null,
    val isLoading: Boolean = false,
    val verses: Map<Int, VerseTafsir> = emptyMap(),
    val error: String? = null,
    val fromCache: Boolean = false
)

class TafsirViewModel(private val repository: AlQuranCloudTafsirRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(TafsirUiState())
    val uiState: StateFlow<TafsirUiState> = _uiState.asStateFlow()

    fun load(surahNumber: Int, forceRefresh: Boolean = false) {
        val current = _uiState.value
        if (!forceRefresh && current.surahNumber == surahNumber &&
            (current.isLoading || current.verses.isNotEmpty())
        ) return
        viewModelScope.launch {
            _uiState.value = TafsirUiState(surahNumber = surahNumber, isLoading = true)
            try {
                val result = repository.getSurahTafsir(surahNumber, forceRefresh)
                _uiState.value = TafsirUiState(
                    surahNumber = surahNumber,
                    verses = result.verses.associateBy { it.verseNumber },
                    fromCache = result.fromCache
                )
            } catch (error: Exception) {
                _uiState.value = TafsirUiState(
                    surahNumber = surahNumber,
                    error = error.message ?: "تعذر تحميل التفسير الميسّر"
                )
            }
        }
    }
}

class TafsirViewModelFactory(
    private val repository: AlQuranCloudTafsirRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(TafsirViewModel::class.java))
        return TafsirViewModel(repository) as T
    }
}
