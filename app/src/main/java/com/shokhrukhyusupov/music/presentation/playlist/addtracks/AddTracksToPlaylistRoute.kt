package com.shokhrukhyusupov.music.presentation.playlist.addtracks

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun AddTracksToPlaylistRoute(
    onBackClick: () -> Unit,
    onTracksAdded: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AddTracksToPlaylistViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.errorMessage) {
        val message = uiState.errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.consumeErrorMessage()
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                AddTracksToPlaylistViewModel.AddTracksEvent.Saved -> onTracksAdded()
            }
        }
    }

    AddTracksToPlaylistScreen(
        tracks = uiState.tracks,
        playlistTrackIds = uiState.playlistTrackIds,
        selectedTrackIds = uiState.selectedTrackIds,
        searchQuery = uiState.searchQuery,
        isLoading = uiState.isLoading,
        loadError = uiState.loadError,
        onRetry = viewModel::loadData,
        isAdding = uiState.isAdding,
        snackbarHostState = snackbarHostState,
        onBackClick = onBackClick,
        onSearchQueryChange = viewModel::onSearchQueryChange,
        onToggleTrackSelection = viewModel::toggleTrackSelection,
        onConfirmClick = viewModel::addSelectedTracks,
        modifier = modifier,
    )
}
