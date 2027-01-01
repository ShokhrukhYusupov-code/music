package com.shokhrukhyusupov.music.presentation.playlist.addtracks

import com.shokhrukhyusupov.music.R
import com.shokhrukhyusupov.music.domain.model.FAVORITES_ID
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shokhrukhyusupov.music.domain.repository.ArtistRepository
import com.shokhrukhyusupov.music.domain.repository.PlaylistRepository
import com.shokhrukhyusupov.music.domain.repository.TrackRepository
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
    private val trackRepository: TrackRepository,
    private val artistRepository: ArtistRepository,
) : ViewModel() {

    private val playlistId: String = checkNotNull(savedStateHandle["playlistId"])

    private val _uiState = MutableStateFlow(AddTracksToPlaylistUiState(isLoading = true))
    val uiState: StateFlow<AddTracksToPlaylistUiState> = _uiState.asStateFlow()

    private val _events = Channel<AddTracksEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        loadData()
    }

    fun loadData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            val tracksResult = if (playlistId == FAVORITES_ID) Result.success(device.scan().tracks)
                else trackRepository.getTracks()
            val playlistResult = playlistRepository.getPlaylistById(playlistId)
            val artistsResult = if (playlistId == FAVORITES_ID) Result.success(emptyList()) else artistRepository.getArtists()

            playlistResult.fold(
                onSuccess = { playlist ->
                    val artistNames = artistsResult
                        .getOrDefault(emptyList())
                        .associate { it.id to it.name }

                    val uiTracks = tracksResult.getOrDefault(emptyList()).map { track ->
                        TrackUiModel(
                            track = track,
                            artistName = track.artistName ?: artistNames[track.artistId]
                                ?.takeIf { it.isNotBlank() }
                                ?: track.artistId,
                        )
                    }

                    _uiState.update {
                        it.copy(
                            tracks = uiTracks,
                            playlistTrackIds = playlist.trackIds.toSet(),
                            selectedTrackIds = emptySet(),
                            isLoading = false,
                            errorMessage = if (tracksResult.isFailure) strings[R.string.scan_failed] else null,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = strings[R.string.scan_failed],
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
