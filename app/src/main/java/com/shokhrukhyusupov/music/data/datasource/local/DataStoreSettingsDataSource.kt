package com.shokhrukhyusupov.music.data.datasource.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.shokhrukhyusupov.music.domain.model.AppLanguage
import com.shokhrukhyusupov.music.domain.model.AppSettings
import com.shokhrukhyusupov.music.domain.model.AppTheme
import com.shokhrukhyusupov.music.domain.model.AudioQuality
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject

class DataStoreSettingsDataSource @Inject constructor(
    private val dataStore: DataStore<Preferences>
) : LocalSettingsDataSource {

    override val settings: Flow<AppSettings> =
        dataStore.data
            .catch { exception ->
                if (exception is IOException) {
                    emit(emptyPreferences())
                } else {
                    throw exception
                }
            }
            .map { preferences ->
                preferences.toAppSettings()
            }

    override suspend fun updateSettings(
        update: (AppSettings) -> AppSettings
    ) {
        dataStore.edit { preferences ->
            val currentSettings = preferences.toAppSettings()
            val updatedSettings = update(currentSettings)

            preferences[Keys.THEME] = updatedSettings.theme.name
            preferences[Keys.LANGUAGE] = updatedSettings.language.name

            preferences[Keys.AUDIO_QUALITY] = updatedSettings.audioQuality.name
            preferences[Keys.CROSSFADE_ENABLED] = updatedSettings.crossfadeEnabled
            preferences[Keys.AUTO_PLAY_ENABLED] = updatedSettings.autoPlayEnabled

            preferences[Keys.DOWNLOAD_QUALITY] = updatedSettings.downloadQuality.name
            preferences[Keys.DOWNLOAD_OVER_WIFI_ONLY] =
                updatedSettings.downloadOverWifiOnly

            preferences[Keys.PUSH_NOTIFICATIONS_ENABLED] =
                updatedSettings.pushNotificationsEnabled

            preferences[Keys.NEW_RELEASES_NOTIFICATIONS_ENABLED] =
                updatedSettings.newReleasesNotificationsEnabled

            preferences[Keys.RECOMMENDATIONS_NOTIFICATIONS_ENABLED] =
                updatedSettings.recommendationsNotificationsEnabled
        }
    }

    private fun Preferences.toAppSettings() = AppSettings(
        theme = this[Keys.THEME].toEnumOrDefault(AppTheme.SYSTEM),
        language = this[Keys.LANGUAGE].toEnumOrDefault(AppLanguage.SYSTEM),

        audioQuality = this[Keys.AUDIO_QUALITY]
            .toEnumOrDefault(AudioQuality.HIGH),

        crossfadeEnabled = this[Keys.CROSSFADE_ENABLED] ?: false,
        autoPlayEnabled = this[Keys.AUTO_PLAY_ENABLED] ?: true,

        downloadQuality = this[Keys.DOWNLOAD_QUALITY]
            .toEnumOrDefault(AudioQuality.HIGH),

        downloadOverWifiOnly = this[Keys.DOWNLOAD_OVER_WIFI_ONLY] ?: false,

        pushNotificationsEnabled =
            this[Keys.PUSH_NOTIFICATIONS_ENABLED] ?: true,

        newReleasesNotificationsEnabled =
            this[Keys.NEW_RELEASES_NOTIFICATIONS_ENABLED] ?: true,

        recommendationsNotificationsEnabled =
            this[Keys.RECOMMENDATIONS_NOTIFICATIONS_ENABLED] ?: true
    )

    private inline fun <reified T : Enum<T>> String?.toEnumOrDefault(
        default: T
    ): T =
        this?.let { value ->
            enumValues<T>().firstOrNull { it.name == value }
        } ?: default

    private object Keys {
        val THEME = stringPreferencesKey("theme")
        val LANGUAGE = stringPreferencesKey("language")

        val AUDIO_QUALITY = stringPreferencesKey("audio_quality")
        val CROSSFADE_ENABLED = booleanPreferencesKey("crossfade_enabled")
        val AUTO_PLAY_ENABLED = booleanPreferencesKey("auto_play_enabled")

        val DOWNLOAD_QUALITY = stringPreferencesKey("download_quality")
        val DOWNLOAD_OVER_WIFI_ONLY =
            booleanPreferencesKey("download_over_wifi_only")

        val PUSH_NOTIFICATIONS_ENABLED =
            booleanPreferencesKey("push_notifications_enabled")

        val NEW_RELEASES_NOTIFICATIONS_ENABLED =
            booleanPreferencesKey("new_releases_notifications_enabled")

        val RECOMMENDATIONS_NOTIFICATIONS_ENABLED =
            booleanPreferencesKey("recommendations_notifications_enabled")
    }
}
