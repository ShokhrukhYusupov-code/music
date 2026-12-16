package com.shokhrukhyusupov.music.presentation.playlist

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun PlaylistDetailRoute(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PlaylistDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    PlaylistDetailScreen(
        uiState = uiState,
        onBackClick = onBackClick,
        onRetry = viewModel::loadPlaylistDetails,
        onShowAddTrackDialog = viewModel::showAddTrackDialog,
        onAddTrack = viewModel::addTrack,
        onRemoveTrack = viewModel::removeTrack,
        onPlayAll = viewModel::playAll,
        onTrackClick = viewModel::onTrackClick,
        onConsumeError = viewModel::consumeErrorMessage,
        modifier = modifier,
    )
}