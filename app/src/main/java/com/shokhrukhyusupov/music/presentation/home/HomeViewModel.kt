package com.shokhrukhyusupov.music.presentation.home

import com.shokhrukhyusupov.music.R
import com.shokhrukhyusupov.music.data.repository.LibraryFolderStore
import com.shokhrukhyusupov.music.domain.model.LibraryFolder
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shokhrukhyusupov.music.playback.PlaybackController
import com.shokhrukhyusupov.music.presentation.model.TrackUiModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val strings: com.shokhrukhyusupov.music.core.locale.LocalStrings,
    store: LibraryFolderStore,
    private val device: com.shokhrukhyusupov.music.data.datasource.local.DeviceMusic,
    private val playbackController: PlaybackController,
) : ViewModel() {

    private val filterStore = store.forHome()
    val catalog = device.catalog
    fun refresh() = device.refresh(false)

    private val _uiState = MutableStateFlow(HomeUiState(isLoading = true))
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        playbackController.connect()
        observePlayback()
        viewModelScope.launch {
            try {
                val folders = filterStore.read()
                val order = filterStore.readOrder()
                _uiState.update { it.copy(folders = folders, order = order, filtersReady = true) }
            } catch (e: java.io.IOException) {
                _uiState.update { it.copy(errorMessage = strings[R.string.library_load_failed], filtersReady = true) }
            }
        }
        viewModelScope.launch {
            device.scan()
            device.catalog.distinctUntilChangedBy { it.tracks }.collect { snapshot ->
                val items = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                    snapshot.tracks.map { TrackUiModel(it, it.artistName.orEmpty()) }
                }
                _uiState.update { it.copy(tracks = items, isLoading = false) }
            }
        }
    }

    suspend fun changeFolder(folder: LibraryFolder, delete: Boolean) {
        val folders = filterStore.change(folder, delete)
        _uiState.update { it.copy(folders = folders) }
    }

    fun reorderTabs(order: List<String>) {
        val previous = uiState.value.order
        _uiState.update { it.copy(order = order) }
        viewModelScope.launch {
            filterStore.persistOrder(order, previous) { saved ->
                _uiState.update { if (it.order == order) it.copy(order = saved, errorMessage = strings[R.string.folder_error]) else it }
            }
        }
    }

    fun onTrackClick(item: TrackUiModel, queue: List<TrackUiModel>) {
        playbackController.onTrackUiClicked(item, queue)
    }

    private fun observePlayback() {
        viewModelScope.launch {
            playbackController.state
                .distinctUntilChangedBy { Triple(it.currentTrackId, it.isPlaying, it.errorMessage) }
                .collect { playback ->
                _uiState.update { current ->
                    current.copy(
                        currentTrackId = playback.currentTrackId,
                        isPlaying = playback.isPlaying,
                        errorMessage = playback.errorMessage ?: current.errorMessage,
                    )
                }
            }
        }
    }

    fun onDismissError() {
        playbackController.clearError()
        _uiState.update { it.copy(errorMessage = null) }
    }


}
