package com.shokhrukhyusupov.music.presentation.home

import com.shokhrukhyusupov.music.presentation.model.TrackUiModel
import com.shokhrukhyusupov.music.domain.model.LibraryFolder

data class HomeUiState(
    val folders: List<LibraryFolder> = emptyList(),
    val order: List<String> = emptyList(),
    val filtersReady: Boolean = false,
    val tracks: List<TrackUiModel> = emptyList(),
    val currentTrackId: String? = null,
    val isPlaying: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
)