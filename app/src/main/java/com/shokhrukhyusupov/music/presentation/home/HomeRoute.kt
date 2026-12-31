package com.shokhrukhyusupov.music.presentation.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun HomeRoute(
    onOpenDrawer: () -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    HomeScreen(
        onSearchClick = onSearch,
        tracks = uiState.tracks,
        onTrackClick = viewModel::onTrackClick,
        modifier = modifier,
        onOpenDrawer = onOpenDrawer,
        currentTrackId = uiState.currentTrackId,
        isPlaying = uiState.isPlaying,
        errorMessage = uiState.errorMessage,
        onDismissError = viewModel::onDismissError,
    )
}