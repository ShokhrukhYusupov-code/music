package com.shokhrukhyusupov.music.presentation.playlist

import com.shokhrukhyusupov.music.domain.model.Playlist
import com.shokhrukhyusupov.music.domain.model.Track

sealed interface PlaylistDetailUiState {
    data object Loading : PlaylistDetailUiState

    data class Error(
        val message: String,
    ) : PlaylistDetailUiState

    data class Success(
        val playlist: Playlist,
        val tracks: List<Track> = emptyList(),
        val availableTracks: List<Track> = emptyList(),
        val isAddTrackDialogVisible: Boolean = false,
        val currentTrackId: String? = null,
        val isPlaying: Boolean = false,
    ) : PlaylistDetailUiState
}