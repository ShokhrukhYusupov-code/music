package com.shokhrukhyusupov.music.presentation.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.shokhrukhyusupov.music.domain.model.AppLanguage

@Composable
fun LanguageSelectionDialog(
    selectedLanguage: AppLanguage,
    onDismiss: () -> Unit,
    onLanguageSelected: (AppLanguage) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Язык приложения")
        },
        text = {
            Column {
                AppLanguage.entries.forEach { language ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedLanguage == language,
                            onClick = { onLanguageSelected(language) }
                        )

                        Text(
                            text = when (language) {
                                AppLanguage.SYSTEM -> "Системный"
                                AppLanguage.RUSSIAN -> "Русский"
                                AppLanguage.ENGLISH -> "English"
                                AppLanguage.UZBEK -> "O‘zbekcha"
                            },
                            modifier = Modifier.clickable {
                                onLanguageSelected(language)
                            }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Готово")
            }
        }
    )
}
