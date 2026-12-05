package com.shokhrukhyusupov.music.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shokhrukhyusupov.music.core.ui.theme.AppTheme

@Composable
fun App(
    viewModel: AppViewModel = hiltViewModel(),
    content: @Composable () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    AppTheme(
        appTheme = settings.theme
    ) {
        content()
    }
}