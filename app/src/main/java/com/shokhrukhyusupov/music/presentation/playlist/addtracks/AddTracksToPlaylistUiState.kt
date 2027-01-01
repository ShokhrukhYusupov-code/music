package com.shokhrukhyusupov.music.presentation.playlist.addtracks

import com.shokhrukhyusupov.music.presentation.model.TrackUiModel

data class AddTracksToPlaylistUiState(
    val tracks: List<TrackUiModel> = emptyList(),
    val playlistTrackIds: Set<String> = emptySet(),
    val selectedTrackIds: Set<String> = emptySet(),
    val searchQuery: String = "",
    val isLoading: Boolean = false,
    val isAdding: Boolean = false,
    val loadError: Int? = null,
    val errorMessage: String? = null,
)
