package com.shokhrukhyusupov.music.presentation.playlist

import kotlinx.coroutines.flow.distinctUntilChangedBy
import com.shokhrukhyusupov.music.R
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shokhrukhyusupov.music.domain.model.Track
import com.shokhrukhyusupov.music.domain.repository.PlaylistRepository
import com.shokhrukhyusupov.music.playback.PlaybackController
import com.shokhrukhyusupov.music.presentation.model.TrackUiModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PlaylistDetailViewModel @Inject constructor(
    private val strings: com.shokhrukhyusupov.music.core.locale.LocalStrings,
    savedStateHandle: SavedStateHandle,
    private val playlistRepository: PlaylistRepository,
    private val device: com.shokhrukhyusupov.music.data.datasource.local.DeviceMusic,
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
            device.catalog.collect { if (!it.loading) loadPlaylistDetails() }
        }
    }

    fun loadPlaylistDetails() {
        playlistJob?.cancel()
        playlistJob = viewModelScope.launch {
            _uiState.value = PlaylistDetailUiState.Loading
            val snapshot = device.catalog.value
            val catalog = snapshot.tracks.associateBy { it.id }
            playlistRepository.observePlaylist(playlistId).collect { result ->
                val playlist = result.getOrElse {
                    _uiState.value = PlaylistDetailUiState.Error(
                        strings[R.string.playlist_load_failed],
                    )
                    return@collect
                }

                val tracks = playlist.trackIds.mapNotNull { catalog[it]?.toUiModel(null) }
                val excluded = playlist.trackIds.count { it in snapshot.excludedIds }
                val playback = playbackController.state.value
                _uiState.value = PlaylistDetailUiState.Success(
                    playlist = playlist,
                    tracks = tracks,
                    excluded = excluded,
                    unavailable = playlist.trackIds.size - tracks.size - excluded,
                    currentTrackId = playback.currentTrackId,
                    isPlaying = playback.isPlaying,
                )
            }
        }
    }

    private fun Track.toUiModel(artistName: String?): TrackUiModel {
        return TrackUiModel(
            track = this,
            artistName = this.artistName ?: artistName ?: strings[R.string.device_unknown],
        )
    }

    fun removeTrack(trackId: String) {
        viewModelScope.launch {
            playlistRepository.removeTrackFromPlaylist(
                playlistId = playlistId,
                trackId = trackId,
            ).onFailure { error ->
                setErrorMessage(strings[R.string.playlist_remove_failed])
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
            playbackController.state
                .distinctUntilChangedBy { Triple(it.currentTrackId, it.isPlaying, it.errorMessage) }
                .collect { playback ->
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
