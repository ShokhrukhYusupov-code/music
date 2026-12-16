package com.shokhrukhyusupov.music.presentation.playlist

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.shokhrukhyusupov.music.domain.model.Track
import com.shokhrukhyusupov.music.domain.repository.ArtistRepository
import com.shokhrukhyusupov.music.domain.repository.PlaylistRepository
import com.shokhrukhyusupov.music.domain.repository.TrackRepository
import com.shokhrukhyusupov.music.playback.PlaybackController
import com.shokhrukhyusupov.music.presentation.playlist.model.PlaylistTrackUiModel

import dagger.hilt.android.lifecycle.HiltViewModel

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

import javax.inject.Inject

@HiltViewModel
class PlaylistDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val playlistRepository: PlaylistRepository,
    private val trackRepository: TrackRepository,
    private val artistRepository: ArtistRepository,
    private val playbackController: PlaybackController,
) : ViewModel() {

    private val playlistId: String = checkNotNull(savedStateHandle["playlistId"])

    private val _uiState = MutableStateFlow<PlaylistDetailUiState>(PlaylistDetailUiState.Loading)
    val uiState: StateFlow<PlaylistDetailUiState> = _uiState.asStateFlow()

    init {
        playbackController.connect()
        observePlayback()
        loadPlaylistDetails()
    }

    fun loadPlaylistDetails() {
        viewModelScope.launch {
            _uiState.value = PlaylistDetailUiState.Loading

            val playlistResult = playlistRepository.getPlaylistById(playlistId)
            val allTracksResult = trackRepository.getTracks()
            val artistsResult = artistRepository.getArtists()

            playlistResult.fold(
                onSuccess = { playlist ->
                    val allTracks = allTracksResult.getOrDefault(emptyList())
                    val allArtists = artistsResult.getOrDefault(emptyList())

                    val trackMap = allTracks.associateBy { it.id }
                    val artistMap = allArtists.associateBy { it.id }

                    val playlistTracks = playlist.trackIds.mapNotNull { id ->
                        trackMap[id]?.let { track ->
                            PlaylistTrackUiModel(
                                track = track,
                                artistName = artistMap[track.artistId]?.name
                                    ?: "Неизвестный исполнитель",
                            )
                        }
                    }

                    val playback = playbackController.state.value

                    _uiState.value = PlaylistDetailUiState.Success(
                        playlist = playlist,
                        tracks = playlistTracks,
                        availableTracks = allTracks,
                        currentTrackId = playback.currentTrackId,
                        isPlaying = playback.isPlaying,
                        errorMessage = allTracksResult.exceptionOrNull()?.message
                            ?: artistsResult.exceptionOrNull()?.message,
                    )
                },
                onFailure = { error ->
                    _uiState.value = PlaylistDetailUiState.Error(
                        error.message ?: "Не удалось загрузить плейлист",
                    )
                },
            )
        }
    }

    fun showAddTrackDialog(show: Boolean) {
        _uiState.update { current ->
            if (current is PlaylistDetailUiState.Success) {
                current.copy(isAddTrackDialogVisible = show)
            } else {
                current
            }
        }
    }

    fun addTrack(trackId: String) {
        viewModelScope.launch {
            playlistRepository.addTrackToPlaylist(playlistId = playlistId, trackId = trackId)
                .onSuccess {
                    showAddTrackDialog(false)
                    loadPlaylistDetails()
                }
                .onFailure { error ->
                    setErrorMessage(error.message ?: "Не удалось добавить трек")
                }
        }
    }

    fun removeTrack(trackId: String) {
        viewModelScope.launch {
            playlistRepository.removeTrackFromPlaylist(playlistId = playlistId, trackId = trackId)
                .onSuccess {
                    loadPlaylistDetails()
                }
                .onFailure { error ->
                    setErrorMessage(error.message ?: "Не удалось удалить трек")
                }
        }
    }

    fun playAll() {
        val current = _uiState.value as? PlaylistDetailUiState.Success ?: return
        val tracks = current.tracks.map { it.track }

        val firstTrack = tracks.firstOrNull() ?: return

        playbackController.onTrackClicked(
            track = firstTrack,
            playlist = tracks,
        )
    }

    fun onTrackClick(track: Track) {
        val current = _uiState.value as? PlaylistDetailUiState.Success ?: return
        val tracks = current.tracks.map { it.track }

        if (tracks.isEmpty()) return

        playbackController.onTrackClicked(
            track = track,
            playlist = tracks,
        )
    }

    fun consumeErrorMessage() {
        _uiState.update { current ->
            if (current is PlaylistDetailUiState.Success) {
                current.copy(errorMessage = null)
            } else {
                current
            }
        }
    }

    private fun setErrorMessage(message: String) {
        _uiState.update { current ->
            if (current is PlaylistDetailUiState.Success) {
                current.copy(errorMessage = message)
            } else {
                current
            }
        }
    }

    private fun observePlayback() {
        viewModelScope.launch {
            playbackController.state.collect { playback ->
                _uiState.update { current ->
                    if (current is PlaylistDetailUiState.Success) {
                        current.copy(
                            currentTrackId = playback.currentTrackId,
                            isPlaying = playback.isPlaying,
                        )
                    } else {
                        current
                    }
                }
            }
        }
    }

    override fun onCleared() {
        playbackController.release()
    }
}