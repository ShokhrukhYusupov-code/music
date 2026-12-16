package com.shokhrukhyusupov.music.presentation.playlist

import com.shokhrukhyusupov.music.domain.model.Playlist
import com.shokhrukhyusupov.music.domain.model.Track
import com.shokhrukhyusupov.music.presentation.playlist.model.PlaylistTrackUiModel

sealed interface PlaylistDetailUiState {
    data object Loading : PlaylistDetailUiState

    data class Error(
        val message: String,
    ) : PlaylistDetailUiState

    data class Success(
        val playlist: Playlist,
        val tracks: List<PlaylistTrackUiModel> = emptyList(),
        val availableTracks: List<Track> = emptyList(),
        val isAddTrackDialogVisible: Boolean = false,
        val currentTrackId: String? = null,
        val isPlaying: Boolean = false,
        val errorMessage: String? = null,
    ) : PlaylistDetailUiState
}