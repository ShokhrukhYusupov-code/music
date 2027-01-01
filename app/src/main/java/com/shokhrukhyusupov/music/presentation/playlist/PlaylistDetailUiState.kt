package com.shokhrukhyusupov.music.presentation.playlist

import com.shokhrukhyusupov.music.domain.model.Playlist
import com.shokhrukhyusupov.music.presentation.model.TrackUiModel

sealed interface PlaylistDetailUiState {
    data object Loading : PlaylistDetailUiState

    data class Error(
        val message: String,
    ) : PlaylistDetailUiState

    data class Success(
        val playlist: Playlist,
        val unavailable: Int = 0,
        val excluded: Int = 0,
        val tracks: List<TrackUiModel> = emptyList(),
        val currentTrackId: String? = null,
        val isPlaying: Boolean = false,
        val errorMessage: String? = null,
    ) : PlaylistDetailUiState
}
