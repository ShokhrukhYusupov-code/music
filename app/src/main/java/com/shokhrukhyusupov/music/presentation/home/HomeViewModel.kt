package com.shokhrukhyusupov.music.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shokhrukhyusupov.music.domain.model.Track
import com.shokhrukhyusupov.music.domain.repository.TrackRepository
import com.shokhrukhyusupov.music.playback.PlaybackController
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val trackRepository: TrackRepository,
    private val playbackController: PlaybackController,
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState(isLoading = true))
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        playbackController.connect()
        observePlayback()
        loadTracks()
    }

    fun loadTracks() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            trackRepository.getTracks()
                .onSuccess { tracks ->
                    _uiState.update {
                        it.copy(
                            tracks = tracks,
                            isLoading = false,
                            errorMessage = null,
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message ?: "Не удалось загрузить треки",
                        )
                    }
                }
        }
    }

    fun onTrackClick(track: Track) {
        val currentTracks = _uiState.value.tracks
        if (currentTracks.isEmpty()) return
        playbackController.onTrackClicked(
            track = track,
            playlist = currentTracks,
        )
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

    override fun onCleared() {
        playbackController.release()
    }
}