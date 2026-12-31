package com.shokhrukhyusupov.music.presentation.playlist

import androidx.lifecycle.SavedStateHandle
import com.shokhrukhyusupov.music.domain.model.FAVORITES_ID
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shokhrukhyusupov.music.domain.model.Track
import com.shokhrukhyusupov.music.domain.repository.ArtistRepository
import com.shokhrukhyusupov.music.domain.repository.PlaylistRepository
import com.shokhrukhyusupov.music.domain.repository.TrackRepository
import com.shokhrukhyusupov.music.playback.PlaybackController
import com.shokhrukhyusupov.music.presentation.model.TrackUiModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PlaylistDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val playlistRepository: PlaylistRepository,
    private val device: com.shokhrukhyusupov.music.data.datasource.local.DeviceMusic,
    private val trackRepository: TrackRepository,
    private val artistRepository: ArtistRepository,
    private val playbackController: PlaybackController,
) : ViewModel() {

    private val playlistId: String = checkNotNull(savedStateHandle["playlistId"])

    private val _uiState = MutableStateFlow<PlaylistDetailUiState>(
        PlaylistDetailUiState.Loading,
    )
    val uiState: StateFlow<PlaylistDetailUiState> = _uiState.asStateFlow()

    private var playlistJob: Job? = null

    init {
        playbackController.connect()
        observePlayback()
        viewModelScope.launch {
            device.scan()
            device.catalog.distinctUntilChangedBy { it.tracks }.collect { loadPlaylistDetails() }
        }
    }

    fun loadPlaylistDetails() {
        playlistJob?.cancel()
        playlistJob = viewModelScope.launch {
            _uiState.value = PlaylistDetailUiState.Loading
            val catalog = mutableMapOf<String, TrackUiModel>()
            playlistRepository.observePlaylist(playlistId).collect { result ->
                val playlist = result.getOrElse {
                    _uiState.value = PlaylistDetailUiState.Error(
                        it.message ?: "Не удалось загрузить плейлист",
                    )
                    return@collect
                }

                var error: String? = null
                if (playlistId == FAVORITES_ID) {
                    for (track in device.catalog.value.tracks) {
                        catalog[track.id] = track.toUiModel(null)
                    }
                } else if (playlist.trackIds.any { it !in catalog }) {
                    val tracks = trackRepository.getTracks()
                    val artists = artistRepository.getArtists()
                    val names = artists.getOrDefault(emptyList()).associateBy { it.id }
                    for (track in tracks.getOrDefault(emptyList())) {
                        catalog[track.id] = track.toUiModel(names[track.artistId]?.name)
                    }
                    error = tracks.exceptionOrNull()?.message ?: artists.exceptionOrNull()?.message
                }

                val playback = playbackController.state.value
                _uiState.value = PlaylistDetailUiState.Success(
                    playlist = playlist,
                    tracks = playlist.trackIds.mapNotNull(catalog::get),
                    currentTrackId = playback.currentTrackId,
                    isPlaying = playback.isPlaying,
                    errorMessage = error,
                )
            }
        }
    }

    private fun Track.toUiModel(artistName: String?): TrackUiModel {
        return TrackUiModel(
            track = this,
            artistName = this.artistName ?: artistName ?: "Неизвестный исполнитель",
        )
    }

    fun removeTrack(trackId: String) {
        viewModelScope.launch {
            playlistRepository.removeTrackFromPlaylist(
                playlistId = playlistId,
                trackId = trackId,
            ).onFailure { error ->
                setErrorMessage(error.message ?: "Не удалось удалить трек")
            }
        }
    }

    fun playAll() {
        val current = _uiState.value as? PlaylistDetailUiState.Success ?: return
        playbackController.playPlaylist(current.tracks)
    }

    fun onTrackClick(trackUiModel: TrackUiModel) {
        val current = _uiState.value as? PlaylistDetailUiState.Success ?: return
        playbackController.onTrackUiClicked(trackUiModel, current.tracks)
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


}