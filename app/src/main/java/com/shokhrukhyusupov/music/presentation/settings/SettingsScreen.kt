package com.shokhrukhyusupov.music.presentation.settings

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Storage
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
    onDevice: () -> Unit,
    onSettingsChange: ((AppSettings) -> AppSettings) -> Unit
) {
    val context = LocalContext.current
    var currentLanguage by remember { mutableStateOf(AppLanguageManager.readSavedLanguageSync(context)) }
    androidx.lifecycle.compose.LifecycleResumeEffect(context) {
        currentLanguage = AppLanguageManager.readSavedLanguageSync(context)
        onPauseOrDispose { }
    }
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
            selectedLanguage = currentLanguage,
            onDismiss = { showLanguageDialog = false },
            onLanguageSelected = { language ->
                onSettingsChange {
                    it.copy(language = language)
                }
                currentLanguage = language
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
                            when (currentLanguage) {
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
                        icon = Icons.Outlined.Storage,
                        title = stringResource(R.string.device_music),
                        subtitle = stringResource(R.string.device_settings),
                        onClick = onDevice,
                    )
                }
            }
        }
    }
}
