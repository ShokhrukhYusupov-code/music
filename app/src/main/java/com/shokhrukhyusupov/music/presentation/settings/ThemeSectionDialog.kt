package com.shokhrukhyusupov.music.presentation.settings

import androidx.compose.foundation.clickable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.shokhrukhyusupov.music.domain.model.AppTheme

@Composable
fun ThemeSelectionDialog(
    selectedTheme: AppTheme,
    onDismiss: () -> Unit,
    onThemeSelected: (AppTheme) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Тема оформления")
        },
        text = {
            androidx.compose.foundation.layout.Column {
                AppTheme.entries.forEach { theme ->
                    androidx.compose.foundation.layout.Row(
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedTheme == theme,
                            onClick = { onThemeSelected(theme) }
                        )

                        Text(
                            text = when (theme) {
                                AppTheme.SYSTEM -> "Системная"
                                AppTheme.LIGHT -> "Светлая"
                                AppTheme.DARK -> "Тёмная"
                            },
                            modifier = androidx.compose.ui.Modifier
                                .clickable { onThemeSelected(theme) }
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
