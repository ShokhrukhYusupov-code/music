package com.shokhrukhyusupov.music.presentation.settings

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Equalizer
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LockPerson
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.shokhrukhyusupov.music.R
import com.shokhrukhyusupov.music.core.locale.AppLanguageManager
import com.shokhrukhyusupov.music.core.ui.component.AppScaffold
import com.shokhrukhyusupov.music.core.ui.theme.dimensions
import com.shokhrukhyusupov.music.domain.model.AppLanguage
import com.shokhrukhyusupov.music.domain.model.AppSettings
import com.shokhrukhyusupov.music.domain.model.AppTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onLogoutClick: () -> Unit,
    onDevice: () -> Unit,
    onSettingsChange: ((AppSettings) -> AppSettings) -> Unit
) {
    val context = LocalContext.current
    val guest = com.shokhrukhyusupov.music.presentation.root.LocalGuest.current
    var showThemeDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }

    if (showThemeDialog) {
        ThemeSelectionDialog(
            selectedTheme = state.settings.theme,
            onDismiss = { showThemeDialog = false },
            onThemeSelected = { theme ->
                onSettingsChange {
                    it.copy(theme = theme)
                }
                showThemeDialog = false
            }
        )
    }

    if (showLanguageDialog) {
        LanguageSelectionDialog(
            selectedLanguage = state.settings.language,
            onDismiss = { showLanguageDialog = false },
            onLanguageSelected = { language ->
                onSettingsChange {
                    it.copy(language = language)
                }
                AppLanguageManager.apply(context, language)
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                    (context as? Activity)?.recreate()
                }
                showLanguageDialog = false
            }
        )
    }

    AppScaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.settings_screen_title)) }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.padding(innerPadding),
            contentPadding = PaddingValues(MaterialTheme.dimensions.screenPadding),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.dimensions.paddingMedium)
        ) {
            if (!guest) item {
                SettingsSection {
                    SettingsItem(
                        icon = Icons.Outlined.AccountCircle,
                        title = state.account?.let { "${it.name} ${it.surname}" }
                            ?: stringResource(R.string.account),
                        subtitle = state.account?.phone.orEmpty(),
                        onClick = {}
                    )
                    SettingsDivider()
                    SettingsItem(
                        icon = Icons.Outlined.Verified,
                        title = stringResource(R.string.settings_premium_title),
                        subtitle = stringResource(R.string.settings_premium_subtitle, "12.12.2026"),
                        onClick = {}
                    )
                }
            }

            item {
                SettingsSection {
                    SettingsItem(
                        icon = Icons.Outlined.Brush,
                        title = stringResource(R.string.settings_theme_title),
                        subtitle = stringResource(
                            when (state.settings.theme) {
                                AppTheme.SYSTEM -> R.string.settings_theme_system
                                AppTheme.LIGHT -> R.string.settings_theme_light
                                AppTheme.DARK -> R.string.settings_theme_dark
                            }
                        ),
                        onClick = { showThemeDialog = true }
                    )

                    SettingsDivider()

                    SettingsItem(
                        icon = Icons.Outlined.Language,
                        title = stringResource(R.string.settings_language_title),
                        subtitle = stringResource(
                            when (state.settings.language) {
                                AppLanguage.SYSTEM -> R.string.settings_language_system
                                AppLanguage.RUSSIAN -> R.string.settings_language_russian
                                AppLanguage.ENGLISH -> R.string.settings_language_english
                                AppLanguage.UZBEK -> R.string.settings_language_uzbek
                            }
                        ),
                        onClick = { showLanguageDialog = true }
                    )
                }
            }

            item {
                SettingsSection {
                    SettingsItem(
                        icon = Icons.Outlined.MusicNote,
                        title = stringResource(R.string.settings_audio_quality_title),
                        subtitle = stringResource(R.string.settings_audio_quality_subtitle),
                        onClick = {}
                    )
                    SettingsDivider()
                    SettingsItem(
                        icon = Icons.AutoMirrored.Outlined.VolumeUp,
                        title = stringResource(R.string.settings_equalizer_title),
                        subtitle = stringResource(R.string.settings_equalizer_subtitle),
                        onClick = {}
                    )
                    SettingsDivider()
                    SettingsItem(
                        icon = Icons.Outlined.Equalizer,
                        title = stringResource(R.string.settings_playback_title),
                        subtitle = stringResource(R.string.settings_playback_subtitle),
                        onClick = {}
                    )
                }
            }

            item {
                SettingsSection {
                    SettingsItem(
                        icon = Icons.Outlined.Storage,
                        title = stringResource(R.string.device_music),
                        subtitle = stringResource(R.string.device_settings),
                        onClick = onDevice,
                    )
                    SettingsDivider()
                    SettingsItem(
                        icon = Icons.Outlined.CloudDownload,
                        title = stringResource(R.string.settings_downloads_title),
                        subtitle = stringResource(R.string.settings_downloads_subtitle),
                        onClick = {}
                    )
                    SettingsDivider()
                    SettingsItem(
                        icon = Icons.Outlined.Storage,
                        title = stringResource(R.string.settings_storage_title),
                        subtitle = stringResource(R.string.settings_storage_subtitle, "4.2 GB", "64 GB"),
                        onClick = {}
                    )
                    SettingsDivider()
                    SettingsItem(
                        icon = Icons.Outlined.Delete,
                        title = stringResource(R.string.settings_clear_cache_title),
                        subtitle = stringResource(R.string.settings_clear_cache_subtitle, "1.1 GB"),
                        onClick = {}
                    )
                }
            }

            item {
                SettingsSection {
                    SettingsItem(
                        icon = Icons.Outlined.LockPerson,
                        title = stringResource(R.string.settings_privacy_title),
                        subtitle = stringResource(R.string.settings_privacy_subtitle),
                        onClick = {}
                    )
                    SettingsDivider()
                    SettingsItem(
                        icon = Icons.Outlined.Security,
                        title = stringResource(R.string.settings_sessions_title),
                        subtitle = stringResource(R.string.settings_sessions_subtitle, 3),
                        onClick = {}
                    )
                    SettingsDivider()
                    SettingsItem(
                        icon = Icons.Outlined.NotificationsNone,
                        title = stringResource(R.string.settings_notifications_title),
                        subtitle = stringResource(R.string.settings_notifications_subtitle),
                        onClick = {}
                    )
                }
            }

            item {
                SettingsSection {
                    SettingsItem(
                        icon = Icons.Default.Devices,
                        title = stringResource(R.string.settings_connected_devices_title),
                        subtitle = stringResource(R.string.settings_connected_devices_subtitle),
                        onClick = {}
                    )
                }
            }

            item {
                SettingsSection {
                    SettingsItem(
                        icon = Icons.Outlined.Info,
                        title = stringResource(R.string.settings_version_support_title),
                        subtitle = stringResource(
                            id = R.string.settings_version_privacy_subtitle,
                            state.appVersion
                        ),
                        onClick = {}
                    )
                }
            }

            item {
                SettingsSection {
                    SettingsItem(
                        onClick = onLogoutClick,
                        icon = Icons.AutoMirrored.Filled.Logout,
                        title = stringResource(if (guest) R.string.guest_login else R.string.settings_logout_title),
                        subtitle = stringResource(if (guest) R.string.device_guest else R.string.settings_logout_subtitle),
                        titleColor = MaterialTheme.colorScheme.error,
                        iconTint = MaterialTheme.colorScheme.error,
                        enabled = !state.isLoading,
                    )
                }
            }
        }
    }
}