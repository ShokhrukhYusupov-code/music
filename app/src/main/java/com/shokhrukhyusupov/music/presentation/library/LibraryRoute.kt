package com.shokhrukhyusupov.music.presentation.library

import androidx.compose.runtime.Composable
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel

@Composable
fun LibraryRoute(
    viewModel: LibraryViewModel = hiltViewModel(),
    onPlaylistClick: (String) -> Unit,
    onOpenDrawer: () -> Unit = {}
) {
    LibraryScreen(
        viewModel = viewModel,
        onPlaylistClick = onPlaylistClick,
        onOpenDrawer = onOpenDrawer
    )
}