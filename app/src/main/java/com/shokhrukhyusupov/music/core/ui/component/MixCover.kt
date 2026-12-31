package com.shokhrukhyusupov.music.core.ui.component

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LibraryAdd
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.shokhrukhyusupov.music.domain.model.Mix

@Composable
internal fun MixCover(mix: Mix, modifier: Modifier = Modifier) {
    Icon(
        imageVector = when (mix) {
            Mix.ALL -> Icons.Outlined.LibraryMusic
            Mix.ADDED -> Icons.Outlined.LibraryAdd
            Mix.RECENT -> Icons.Outlined.History
            Mix.FREQUENT -> Icons.Outlined.LocalFireDepartment
            Mix.FORGOTTEN -> Icons.Outlined.EventBusy
            Mix.NEVER -> Icons.Outlined.Explore
        },
        contentDescription = null,
        modifier = modifier,
        tint = MaterialTheme.colorScheme.primary,
    )
}
