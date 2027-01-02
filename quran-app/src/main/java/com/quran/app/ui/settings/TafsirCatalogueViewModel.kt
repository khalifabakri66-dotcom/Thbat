package com.quran.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.quran.app.data.preferences.UserPreferencesRepository
import com.quran.app.data.remote.AlQuranCloudTafsirEditionsRepository
import com.quran.app.data.remote.TafsirEdition
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Immutable screen state for the Arabic tafsir catalogue and saved selection. */
data class TafsirCatalogueUiState(
    val editions: List<TafsirEdition> = emptyList(),
    val selectedId: String = AlQuranCloudTafsirEditionsRepository.DEFAULT_EDITION_ID,
    val selectedName: String = AlQuranCloudTafsirEditionsRepository.DEFAULT_EDITION_NAME,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val error: String? = null,
    val hasLoaded: Boolean = false
)

/**
 * Screen-level state holder. Network access remains in the repository;
 * Compose observes this StateFlow and sends user actions back to the ViewModel.
 */
class TafsirCatalogueViewModel(
    private val catalogueRepository: AlQuranCloudTafsirEditionsRepository,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(TafsirCatalogueUiState())
    val uiState: StateFlow<TafsirCatalogueUiState> = _uiState.asStateFlow()
    private var loadJob: Job? = null

    fun loadIfNeeded(preferredId: String, preferredName: String) {
        val state = _uiState.value
        if (state.hasLoaded || state.isLoading) return
        refresh(preferredId, preferredName)
    }

    fun refresh(
        preferredId: String = _uiState.value.selectedId,
        preferredName: String = _uiState.value.selectedName
    ) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    selectedId = preferredId,
                    selectedName = preferredName,
                    editions = emptyList(),
                    isLoading = true,
                    isSaving = false,
                    error = null,
                    hasLoaded = false
                )
            }
            try {
                val editions = catalogueRepository.getArabicTafsirEditions()
                val selected = editions.firstOrNull { it.identifier == preferredId }
                    ?: editions.firstOrNull {
                        it.identifier == AlQuranCloudTafsirEditionsRepository.DEFAULT_EDITION_ID
                    }
                    ?: editions.first()
                _uiState.update {
                    it.copy(
                        editions = editions,
                        selectedId = selected.identifier,
                        selectedName = selected.displayName,
                        isLoading = false,
                        error = null,
                        hasLoaded = true
                    )
                }
            } catch (failure: CancellationException) {
                throw failure
            } catch (failure: Exception) {
                _uiState.update {
                    it.copy(
                        editions = emptyList(),
                        selectedId = preferredId.ifBlank {
                            AlQuranCloudTafsirEditionsRepository.DEFAULT_EDITION_ID
                        },
                        selectedName = preferredName.ifBlank {
                            AlQuranCloudTafsirEditionsRepository.DEFAULT_EDITION_NAME
                        },
                        isLoading = false,
                        error = failure.message ?: "تعذر تحميل قائمة المفسّرين",
                        hasLoaded = false
                    )
                }
            }
        }
    }

    fun selectTafsir(edition: TafsirEdition, persistImmediately: Boolean) {
        if (_uiState.value.editions.none { it.identifier == edition.identifier }) return
        _uiState.update {
            it.copy(selectedId = edition.identifier, selectedName = edition.displayName, error = null)
        }
        if (persistImmediately) {
            viewModelScope.launch {
                try {
                    preferencesRepository.setPreferredTafsir(edition.identifier, edition.displayName)
                } catch (failure: Exception) {
                    _uiState.update {
                        it.copy(error = failure.message ?: "تعذر حفظ اختيار المفسّر")
                    }
                }
            }
        }
    }

    fun confirmSelection(completeInitialSetup: Boolean) {
        val state = _uiState.value
        if (state.isLoading || state.isSaving || state.selectedId.isBlank()) return
        if (state.editions.none { it.identifier == state.selectedId }) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, error = null) }
            try {
                preferencesRepository.setPreferredTafsir(state.selectedId, state.selectedName)
                if (completeInitialSetup) {
                    preferencesRepository.setTafsirSelectionCompleted(true)
                }
                _uiState.update { it.copy(isSaving = false) }
            } catch (failure: Exception) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        error = failure.message ?: "تعذر حفظ اختيار المفسّر"
                    )
                }
            }
        }
    }

    fun continueWithDefaultTafsir() {
        val state = _uiState.value
        if (state.isSaving) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, error = null) }
            try {
                preferencesRepository.setPreferredTafsir(
                    AlQuranCloudTafsirEditionsRepository.DEFAULT_EDITION_ID,
                    AlQuranCloudTafsirEditionsRepository.DEFAULT_EDITION_NAME
                )
                preferencesRepository.setTafsirSelectionCompleted(true)
                _uiState.update {
                    it.copy(
                        selectedId = AlQuranCloudTafsirEditionsRepository.DEFAULT_EDITION_ID,
                        selectedName = AlQuranCloudTafsirEditionsRepository.DEFAULT_EDITION_NAME,
                        isSaving = false
                    )
                }
            } catch (failure: Exception) {
                _uiState.update {
                    it.copy(isSaving = false, error = failure.message ?: "تعذر حفظ التفسير الافتراضي")
                }
            }
        }
    }

    class Factory(
        private val catalogueRepository: AlQuranCloudTafsirEditionsRepository,
        private val preferencesRepository: UserPreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(TafsirCatalogueViewModel::class.java)) {
                "Unknown ViewModel class: ${modelClass.name}"
            }
            return TafsirCatalogueViewModel(catalogueRepository, preferencesRepository) as T
        }
    }
}
