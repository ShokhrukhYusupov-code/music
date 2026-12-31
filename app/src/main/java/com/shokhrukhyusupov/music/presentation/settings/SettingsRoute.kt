package com.shokhrukhyusupov.music.presentation.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun SettingsRoute(
    onDevice: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    SettingsScreen(
        onDevice = onDevice,
        state = state,
        onLogoutClick = viewModel::logout,
        onSettingsChange = viewModel::updateSettings
    )
}
