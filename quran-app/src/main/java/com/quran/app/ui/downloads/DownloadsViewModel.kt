package com.quran.app.ui.downloads

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quran.app.data.download.AppDownloadManager
import com.quran.app.domain.model.AppDownload
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DownloadsViewModel(
    private val manager: AppDownloadManager
) : ViewModel() {
    val downloads: StateFlow<List<AppDownload>> =
        manager.downloads.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun pause(id: String) = viewModelScope.launch { manager.pause(id) }
    fun resume(id: String) = viewModelScope.launch { manager.resume(id) }
    fun retry(id: String) = viewModelScope.launch { manager.retry(id) }
    fun cancel(id: String) = viewModelScope.launch { manager.cancel(id) }
    fun remove(id: String) = viewModelScope.launch { manager.remove(id) }
}
