package com.shokhrukhyusupov.music.presentation.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.shokhrukhyusupov.music.R
import com.shokhrukhyusupov.music.domain.model.AppLanguage
import com.shokhrukhyusupov.music.domain.model.AppTheme

@Composable
fun <T> SingleChoiceSelectionDialog(
    title: String,
    options: List<T>,
    selectedOption: T,
    optionLabel: @Composable (T) -> String,
    onDismiss: () -> Unit,
    onOptionSelected: (T) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                options.forEach { option ->
                    val isSelected = option == selectedOption
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .selectable(
                                selected = isSelected,
                                onClick = { onOptionSelected(option) },
                                role = Role.RadioButton
                            )
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = null
                        )
                        Text(
                            text = optionLabel(option),
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.dialog_done))
            }
        }
    )
}

@Composable
fun ThemeSelectionDialog(
    selectedTheme: AppTheme,
    onDismiss: () -> Unit,
    onThemeSelected: (AppTheme) -> Unit
) {
    SingleChoiceSelectionDialog(
        title = stringResource(R.string.settings_theme_title),
        options = AppTheme.entries,
        selectedOption = selectedTheme,
        optionLabel = { theme ->
            stringResource(
                when (theme) {
                    AppTheme.SYSTEM -> R.string.settings_theme_system
                    AppTheme.LIGHT -> R.string.settings_theme_light
                    AppTheme.DARK -> R.string.settings_theme_dark
                }
            )
        },
        onDismiss = onDismiss,
        onOptionSelected = onThemeSelected
    )
}

@Composable
fun LanguageSelectionDialog(
    selectedLanguage: AppLanguage,
    onDismiss: () -> Unit,
    onLanguageSelected: (AppLanguage) -> Unit
) {
    SingleChoiceSelectionDialog(
        title = stringResource(R.string.settings_language_title),
        options = AppLanguage.entries,
        selectedOption = selectedLanguage,
        optionLabel = { language ->
            stringResource(
                when (language) {
                    AppLanguage.SYSTEM -> R.string.settings_language_system
                    AppLanguage.RUSSIAN -> R.string.settings_language_russian
                    AppLanguage.ENGLISH -> R.string.settings_language_english
                    AppLanguage.UZBEK -> R.string.settings_language_uzbek
                }
            )
        },
        onDismiss = onDismiss,
        onOptionSelected = onLanguageSelected
    )
}