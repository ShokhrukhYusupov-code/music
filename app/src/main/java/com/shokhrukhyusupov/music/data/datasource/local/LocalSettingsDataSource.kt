package com.shokhrukhyusupov.music.data.datasource.local

import com.shokhrukhyusupov.music.domain.model.AppSettings
import kotlinx.coroutines.flow.Flow

interface LocalSettingsDataSource {

    val settings: Flow<AppSettings>

    suspend fun updateSettings(
        update: (AppSettings) -> AppSettings
    )
}
