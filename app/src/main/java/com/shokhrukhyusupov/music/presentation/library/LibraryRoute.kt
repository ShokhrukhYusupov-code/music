package com.shokhrukhyusupov.music.presentation.library

import androidx.compose.runtime.Composable
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel

@Composable
fun LibraryRoute(
    viewModel: LibraryViewModel = hiltViewModel()
) {
    LibraryScreen(viewModel = viewModel)
}