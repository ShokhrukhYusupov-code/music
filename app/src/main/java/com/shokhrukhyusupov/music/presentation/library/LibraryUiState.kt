package com.shokhrukhyusupov.music.presentation.library

import com.shokhrukhyusupov.music.domain.model.LibraryFolder
import com.shokhrukhyusupov.music.domain.model.Playlist

sealed interface LibraryUiState {
    data object Loading : LibraryUiState

    data class Success(
        val playlists: List<Playlist>,
        val folders: List<LibraryFolder>,
        val order: List<String>,
        val orderError: Boolean = false,
        val creating: Boolean = false,
        val createFailed: Boolean = false,
        val isCreateDialogVisible: Boolean = false,
    ) : LibraryUiState

    data class Error(val message: String) : LibraryUiState
}
