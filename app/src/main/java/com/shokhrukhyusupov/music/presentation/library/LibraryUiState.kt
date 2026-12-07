package com.shokhrukhyusupov.music.presentation.library

import com.shokhrukhyusupov.music.domain.model.Playlist

sealed interface LibraryUiState {
    data object Loading : LibraryUiState

    data class Success(
        val playlists: List<Playlist>,
        val isCreateDialogVisible: Boolean = false,
        val isLoadingMore: Boolean = false,
        val endReached: Boolean = false
    ) : LibraryUiState

    data class Error(val message: String) : LibraryUiState
}