package com.shokhrukhyusupov.music.presentation.home

import com.shokhrukhyusupov.music.presentation.model.TrackUiModel

data class HomeUiState(
    val tracks: List<TrackUiModel> = emptyList(),
    val currentTrackId: String? = null,
    val isPlaying: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
)