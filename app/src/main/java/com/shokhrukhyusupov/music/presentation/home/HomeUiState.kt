package com.shokhrukhyusupov.music.presentation.home

import com.shokhrukhyusupov.music.domain.model.Track

data class HomeUiState(
    val tracks: List<Track> = emptyList(),
    val currentTrackId: String? = null,
    val isPlaying: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
)