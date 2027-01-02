package com.quran.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.quran.app.data.preferences.UserPreferencesRepository
import com.quran.app.data.remote.AudioReciterEdition
import com.quran.app.data.remote.ReciterCatalogueRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Screen-level state holder for the live reciter catalogue.
 *
 * The provider catalogue is fetched by the data layer; this ViewModel applies
 * the app's explicit compatibility policy and exposes immutable UI state.
 * Unknown riwaya compatibility is fail-closed by QuranAudioEditionPolicy.
 */
data class ReciterCatalogueUiState(
    val riwayaId: String = "hafs",
    val editions: List<AudioReciterEdition> = emptyList(),
    val compatibleEditions: List<AudioReciterEdition> = emptyList(),
    val completeReciterCount: Int = 0,
    val isLoading: Boolean = false,
    val error: String? = null
)

class ReciterCatalogueViewModel(
    private val catalogueRepository: ReciterCatalogueRepository,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReciterCatalogueUiState())
    val uiState: StateFlow<ReciterCatalogueUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    fun loadForRiwaya(riwayaId: String) {
        if (_uiState.value.riwayaId == riwayaId &&
            (_uiState.value.isLoading || _uiState.value.editions.isNotEmpty() || _uiState.value.error != null)
        ) return
        refresh(riwayaId)
    }

    fun refresh(riwayaId: String = _uiState.value.riwayaId) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    riwayaId = riwayaId,
                    editions = emptyList(),
                    compatibleEditions = emptyList(),
                    isLoading = true,
                    error = null
                )
            }
            try {
                val compatible = catalogueRepository.getCompleteEditions(riwayaId)
                val editions = compatible
                _uiState.update {
                    it.copy(
                        editions = editions,
                        compatibleEditions = compatible,
                        completeReciterCount = compatible.map { it.name }.distinct().size,
                        isLoading = false,
                        error = null
                    )
                }
            } catch (failure: CancellationException) {
                throw failure
            } catch (failure: Exception) {
                _uiState.update {
                    it.copy(
                        editions = emptyList(),
                        compatibleEditions = emptyList(),
                        completeReciterCount = 0,
                        isLoading = false,
                        error = failure.message ?: "تعذر تحميل قائمة القراء"
                    )
                }
            }
        }
    }

    fun selectReciter(editionId: String) {
        val state = _uiState.value
        if (state.compatibleEditions.none { it.identifier == editionId }) return
        viewModelScope.launch {
            preferencesRepository.setPreferredReciter(editionId)
        }
    }

    fun completeSelection(selectedEditionId: String) {
        val state = _uiState.value
        if (state.isLoading || state.error != null ||
            state.compatibleEditions.none { it.identifier == selectedEditionId }
        ) return
        viewModelScope.launch {
            preferencesRepository.setReciterSelectionCompleted(true)
        }
    }

    class Factory(
        private val catalogueRepository: ReciterCatalogueRepository,
        private val preferencesRepository: UserPreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(ReciterCatalogueViewModel::class.java)) {
                "Unknown ViewModel class: ${modelClass.name}"
            }
            return ReciterCatalogueViewModel(
                catalogueRepository,
                preferencesRepository
            ) as T
        }
    }
}
