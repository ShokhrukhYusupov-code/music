package com.shokhrukhyusupov.music.domain.repository

import com.shokhrukhyusupov.music.domain.model.AppSettings
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {

    val settings: Flow<AppSettings>

    suspend fun updateSettings(
        update: (AppSettings) -> AppSettings
    )
}
