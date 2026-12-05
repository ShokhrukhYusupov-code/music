package com.shokhrukhyusupov.music.presentation.settings

import com.shokhrukhyusupov.music.domain.model.AppSettings

data class SettingsUiState(
    val appVersion: String = "",
    val settings: AppSettings = AppSettings(),
    val isSettingsLoading: Boolean = true,
    val isLoading: Boolean = false,
    val error: String? = null
)