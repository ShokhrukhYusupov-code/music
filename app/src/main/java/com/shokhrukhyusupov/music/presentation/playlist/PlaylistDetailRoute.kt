package com.shokhrukhyusupov.music.presentation.playlist

import com.shokhrukhyusupov.music.domain.model.FAVORITES_ID
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.shokhrukhyusupov.music.core.ui.component.FavoritesCover

@Composable
fun PlaylistDetailRoute(
    onBackClick: () -> Unit,
    onAddTracksClick: (playlistId: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PlaylistDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val errorMessage = (uiState as? PlaylistDetailUiState.Success)?.errorMessage

    LaunchedEffect(errorMessage) {
        if (errorMessage != null) {
            snackbarHostState.showSnackbar(errorMessage)
            viewModel.consumeErrorMessage()
        }
    }

    when (val state = uiState) {
        is PlaylistDetailUiState.Loading -> {
            PlaylistDetailLoadingScreen(
                onBackClick = onBackClick,
                modifier = modifier,
            )
        }

        is PlaylistDetailUiState.Error -> {
            PlaylistDetailErrorScreen(
                message = state.message,
                onBackClick = onBackClick,
                onRetry = viewModel::loadPlaylistDetails,
                modifier = modifier,
            )
        }

        is PlaylistDetailUiState.Success -> {
            val notice = androidx.compose.ui.res.stringResource(
                com.shokhrukhyusupov.music.R.string.playlist_missing, state.excluded, state.unavailable,
            )
            LaunchedEffect(state.excluded, state.unavailable) {
                if (state.excluded + state.unavailable > 0) snackbarHostState.showSnackbar(notice)
            }
            val favorites = state.playlist.id == FAVORITES_ID
            PlaylistDetailScreen(
                modifier = modifier,
                title = state.playlist.title,
                customCover = if (favorites) ({ FavoritesCover(it) }) else null,
                coverUri = state.playlist.coverUri,
                tracks = state.tracks,
                currentTrackId = state.currentTrackId,
                isPlaying = state.isPlaying,
                snackbarHostState = snackbarHostState,
                onBackClick = onBackClick,
                onAddTracksClick = { onAddTracksClick(state.playlist.id) },
                onPlayAll = viewModel::playAll,
                onTrackClick = { item -> viewModel.onTrackClick(item) },
                onRemoveTrack = if (favorites) null else viewModel::removeTrack,
            )
        }
    }
}
