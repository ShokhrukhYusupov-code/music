package com.shokhrukhyusupov.music.presentation.settings

import com.shokhrukhyusupov.music.domain.model.AppSettings

data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val isSettingsLoading: Boolean = true,
    val error: String? = null
)
