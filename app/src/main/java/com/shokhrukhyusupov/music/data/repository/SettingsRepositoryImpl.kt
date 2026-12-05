package com.shokhrukhyusupov.music.data.repository

import com.shokhrukhyusupov.music.data.datasource.local.LocalSettingsDataSource
import com.shokhrukhyusupov.music.domain.model.AppSettings
import com.shokhrukhyusupov.music.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class SettingsRepositoryImpl @Inject constructor(
    private val localSettingsDataSource: LocalSettingsDataSource
) : SettingsRepository {

    override val settings: Flow<AppSettings> =
        localSettingsDataSource.settings

    override suspend fun updateSettings(
        update: (AppSettings) -> AppSettings
    ) {
        localSettingsDataSource.updateSettings(update)
    }
}
