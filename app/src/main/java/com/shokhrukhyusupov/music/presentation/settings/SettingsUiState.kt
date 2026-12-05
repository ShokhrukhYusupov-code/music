package com.shokhrukhyusupov.music.presentation.settings

import com.shokhrukhyusupov.music.domain.model.Account
import com.shokhrukhyusupov.music.domain.model.AppSettings
import com.shokhrukhyusupov.music.domain.model.User

data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val user: User? = null,
    val account: Account? = null,
    val appVersion: String = "",
    val isLoading: Boolean = false,
    val isSettingsLoading: Boolean = true,
    val error: String? = null
)