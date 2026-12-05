package com.shokhrukhyusupov.music.presentation.settings

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.shokhrukhyusupov.music.core.ui.theme.dimensions

@Composable
fun SettingsDivider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        thickness = 0.5.dp,
        modifier = Modifier.padding(
            start = MaterialTheme.dimensions.dividerStartInset,
            end = MaterialTheme.dimensions.dividerEndInset
        )
    )
}