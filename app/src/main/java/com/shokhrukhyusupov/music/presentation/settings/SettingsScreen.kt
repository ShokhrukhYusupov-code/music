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
import com.shokhrukhyusupov.music.presentation.settings.LanguageSelectionDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onLogoutClick: () -> Unit,
    onSettingsChange: ((AppSettings) -> AppSettings) -> Unit
) {
    val context = LocalContext.current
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
        }) { innerPadding ->
        LazyColumn(
            modifier = Modifier.padding(innerPadding),
            contentPadding = PaddingValues(MaterialTheme.dimensions.screenPadding),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.dimensions.paddingMedium)
        ) {
            item {
                SettingsSection {
                    SettingsItem(
                        icon = Icons.Outlined.AccountCircle,
                        title = "Аккаунт",
                        subtitle = "shokhrukh@gmail.com",
                        onClick = {}
                    )
                    SettingsDivider()
                    SettingsItem(
                        icon = Icons.Outlined.Verified,
                        title = "Премиум подписка",
                        subtitle = "Активна до 12.12.2026",
                        onClick = {}
                    )
                }
            }

            item {
                SettingsSection {
                    SettingsItem(
                        icon = Icons.Outlined.Brush,
                        title = "Тема оформления",
                        subtitle = when (state.settings.theme) {
                            AppTheme.SYSTEM -> "Системная"
                            AppTheme.LIGHT -> "Светлая"
                            AppTheme.DARK -> "Тёмная"
                        },
                        onClick = { showThemeDialog = true }
                    )

                    SettingsDivider()

                    SettingsItem(
                        icon = Icons.Outlined.Language,
                        title = "Язык приложения",
                        subtitle = when (state.settings.language) {
                            AppLanguage.SYSTEM -> "Системный"
                            AppLanguage.RUSSIAN -> "Русский"
                            AppLanguage.ENGLISH -> "English"
                            AppLanguage.UZBEK -> "O‘zbekcha"
                        },
                        onClick = { showLanguageDialog = true }
                    )
                }
            }

            item {
                SettingsSection {
                    SettingsItem(
                        icon = Icons.Outlined.MusicNote,
                        title = "Качество аудио",
                        subtitle = "Высокое (Hi-Fi) • Wi-Fi и сотовая связь",
                        onClick = {}
                    )
                    SettingsDivider()
                    SettingsItem(
                        icon = Icons.AutoMirrored.Outlined.VolumeUp,
                        title = "Эквалайзер и эффекты",
                        subtitle = "Превью • Настройка частот",
                        onClick = {}
                    )
                    SettingsDivider()
                    SettingsItem(
                        icon = Icons.Outlined.Equalizer,
                        title = "Параметры треков",
                        subtitle = "Плавный переход (Crossfade) • Автозапуск",
                        onClick = {}
                    )
                }
            }

            item {
                SettingsSection {
                    SettingsItem(
                        icon = Icons.Outlined.CloudDownload,
                        title = "Загрузки и офлайн",
                        subtitle = "Качество скачивания • Папка загрузки",
                        onClick = {}
                    )
                    SettingsDivider()
                    SettingsItem(
                        icon = Icons.Outlined.Storage,
                        title = "Использование памяти",
                        subtitle = "Занято 4.2 ГБ из 64 ГБ",
                        onClick = {}
                    )
                    SettingsDivider()
                    SettingsItem(
                        icon = Icons.Outlined.Delete,
                        title = "Очистить кэш",
                        subtitle = "Освободить 1.1 ГБ временных файлов",
                        onClick = {}
                    )
                }
            }

            item {
                SettingsSection {
                    SettingsItem(
                        icon = Icons.Outlined.LockPerson,
                        title = "Конфиденциальность",
                        subtitle = "Публичные плейлисты • История прослушивания",
                        onClick = {}
                    )
                    SettingsDivider()
                    SettingsItem(
                        icon = Icons.Outlined.Security,
                        title = "Устройства и сессии",
                        subtitle = "Активных сеансов: 3",
                        onClick = {}
                    )
                    SettingsDivider()
                    SettingsItem(
                        icon = Icons.Outlined.NotificationsNone,
                        title = "Уведомления",
                        subtitle = "Push-уведомления • Рассылки",
                        onClick = {}
                    )
                }
            }

            item {
                SettingsSection {
                    SettingsItem(
                        icon = Icons.Default.Devices,
                        title = "Подключенные устройства",
                        subtitle = "Google Maps • Автомагнитола • Колонки",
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
                        title = stringResource(R.string.settings_logout_title),
                        subtitle = stringResource(R.string.settings_logout_subtitle),
                        titleColor = MaterialTheme.colorScheme.error,
                        iconTint = MaterialTheme.colorScheme.error,
                        enabled = !state.isLoading,
                    )
                }
            }
        }
    }
}
