package com.shokhrukhyusupov.music.presentation.playlist.addtracks

import com.shokhrukhyusupov.music.R
import com.shokhrukhyusupov.music.domain.model.FAVORITES_ID
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shokhrukhyusupov.music.domain.repository.ArtistRepository
import com.shokhrukhyusupov.music.domain.repository.PlaylistRepository
import com.shokhrukhyusupov.music.data.datasource.local.DeviceCatalog
import com.shokhrukhyusupov.music.presentation.model.TrackUiModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AddTracksToPlaylistViewModel @Inject constructor(
    private val strings: com.shokhrukhyusupov.music.core.locale.LocalStrings,
    savedStateHandle: SavedStateHandle,
    private val device: com.shokhrukhyusupov.music.data.datasource.local.DeviceMusic,
    private val playlistRepository: PlaylistRepository,
    private val artistRepository: ArtistRepository,
) : ViewModel() {

    private val playlistId: String = checkNotNull(savedStateHandle["playlistId"])

    private val _uiState = MutableStateFlow(AddTracksToPlaylistUiState())
    val uiState: StateFlow<AddTracksToPlaylistUiState> = _uiState.asStateFlow()

    private val _events = Channel<AddTracksEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        loadData()
    }

    fun loadData() {
        if (_uiState.value.isLoading) return
        val retry = _uiState.value.loadError != null
        _uiState.update { it.copy(isLoading = true, loadError = null, errorMessage = null) }
        viewModelScope.launch {

            val catalog = device.scan(force = retry)
            val error = catalog.accessError()
            if (error != null) {
                _uiState.update { it.copy(isLoading = false, tracks = emptyList(),
                    selectedTrackIds = emptySet(), loadError = error) }
                return@launch
            }
            val playlistResult = playlistRepository.getPlaylistById(playlistId)
            val artistsResult = if (playlistId == FAVORITES_ID) Result.success(emptyList()) else artistRepository.getArtists()

            playlistResult.fold(
                onSuccess = { playlist ->
                    val uiTracks = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                        val artistNames = artistsResult.getOrDefault(emptyList()).associate { it.id to it.name }
                        catalog.tracks.map { track ->
                            TrackUiModel(
                                track = track,
                                artistName = track.artistName ?: artistNames[track.artistId]
                                    ?.takeIf { it.isNotBlank() } ?: track.artistId,
                            )
                        }
                    }

                    _uiState.update {
                        it.copy(
                            tracks = uiTracks,
                            playlistTrackIds = playlist.trackIds.toSet(),
                            selectedTrackIds = emptySet(),
                            isLoading = false,
                            errorMessage = null,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            loadError = R.string.playlist_load_failed,
                        )
                    }
                },
            )
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun toggleTrackSelection(trackId: String) {
        val current = _uiState.value
        if (trackId in current.playlistTrackIds || current.isAdding) return

        _uiState.update { state ->
            val updated = state.selectedTrackIds.toMutableSet().apply {
                if (!add(trackId)) remove(trackId)
            }
            state.copy(selectedTrackIds = updated)
        }
    }

    fun addSelectedTracks() {
        val current = _uiState.value
        if (current.selectedTrackIds.isEmpty() || current.isAdding) return

        viewModelScope.launch {
            _uiState.update { it.copy(isAdding = true, errorMessage = null) }

            playlistRepository.addTracksToPlaylist(playlistId, current.selectedTrackIds)
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isAdding = false,
                            errorMessage = strings[R.string.playlist_add_error],
                        )
                    }
                    return@launch
                }

            _uiState.update { it.copy(isAdding = false, selectedTrackIds = emptySet()) }
            _events.send(AddTracksEvent.Saved)
        }
    }

    fun consumeErrorMessage() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    sealed interface AddTracksEvent {
        data object Saved : AddTracksEvent
    }
}

internal fun DeviceCatalog.accessError(): Int? = when {
    failed -> R.string.scan_failed
    !allowed -> R.string.scan_access
    else -> null
}
