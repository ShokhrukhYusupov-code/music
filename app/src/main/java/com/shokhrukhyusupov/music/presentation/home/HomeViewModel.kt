package com.shokhrukhyusupov.music.presentation.home

import com.shokhrukhyusupov.music.data.repository.LibraryFolderStore
import com.shokhrukhyusupov.music.domain.model.LibraryFolder
import com.shokhrukhyusupov.music.domain.model.withFolder
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shokhrukhyusupov.music.domain.repository.ArtistRepository
import com.shokhrukhyusupov.music.domain.repository.TrackRepository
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
    store: LibraryFolderStore,
    private val device: com.shokhrukhyusupov.music.data.datasource.local.DeviceMusic,
    private val trackRepository: TrackRepository,
    private val artistRepository: ArtistRepository,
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
                _uiState.update { it.copy(errorMessage = e.message, filtersReady = true) }
            }
        }
        viewModelScope.launch {
            device.scan()
            device.catalog.distinctUntilChangedBy { it.tracks }.collect { loadTracks() }
        }
    }

    suspend fun changeFolder(folder: LibraryFolder, delete: Boolean) {
        val folders = filterStore.update { current ->
            if (delete) current.filterNot { it.id == folder.id } else current.withFolder(folder)
        }
        _uiState.update { it.copy(folders = folders) }
    }

    fun reorderTabs(order: List<String>) {
        val previous = uiState.value.order
        _uiState.update { it.copy(order = order) }
        viewModelScope.launch {
            try {
                filterStore.saveOrder(order)
            } catch (e: java.io.IOException) {
                _uiState.update { if (it.order == order) it.copy(order = previous, errorMessage = e.message) else it }
            }
        }
    }

    fun loadTracks() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(isLoading = true, errorMessage = null)
            }

            val tracksResult = trackRepository.getTracks()

            tracksResult
                .onSuccess { tracks ->
                    val artists = artistRepository.getArtists()
                        .getOrDefault(emptyList())

                    val artistMap = artists.associateBy { it.id }

                    val trackUiModels = tracks.map { track ->
                        TrackUiModel(
                            track = track,
                            artistName = track.artistName ?: artistMap[track.artistId]?.name
                                ?: "Неизвестный исполнитель",
                        )
                    }

                    _uiState.update {
                        it.copy(
                            tracks = trackUiModels,
                            isLoading = false,
                            errorMessage = null,
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message
                                ?: "Не удалось загрузить треки",
                        )
                    }
                }
        }
    }

    fun onTrackClick(item: TrackUiModel, queue: List<TrackUiModel>) {
        playbackController.onTrackUiClicked(item, queue)
    }

    private fun observePlayback() {
        viewModelScope.launch {
            playbackController.state.collect { playback ->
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
