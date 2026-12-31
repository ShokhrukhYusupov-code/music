package com.shokhrukhyusupov.music.core.ui.component.trackactions

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.shokhrukhyusupov.music.core.ui.theme.dimensions

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackActionsBottomSheet(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String,
    onDismiss: () -> Unit,
    coverUrl: String? = null,
    favorite: Boolean = false,
    onFavoriteClick: (() -> Unit)? = null,
    onShareClick: (() -> Unit)? = null,
    onAddToPlaylistClick: (() -> Unit)? = null,
    onRemoveFromPlaylistClick: (() -> Unit)? = null,
    onAddToQueueClick: (() -> Unit)? = null,
    onGoToAlbumClick: (() -> Unit)? = null,
    onGoToArtistClick: (() -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = MaterialTheme.shapes.large,
        modifier = modifier,
        dragHandle = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = MaterialTheme.dimensions.paddingSmall),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(4.dp)
                        .clip(MaterialTheme.shapes.extraLarge)
                        .background(
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                        )
                )
            }
        },
    ) {
        TrackActionsSheetContent(
            title = title,
            subtitle = subtitle,
            coverUrl = coverUrl,
            favorite = favorite,
            onFavoriteClick = wrapAction(onFavoriteClick, onDismiss),
            onShareClick = wrapAction(onShareClick, onDismiss),
            onAddToPlaylistClick = wrapAction(onAddToPlaylistClick, onDismiss),
            onRemoveFromPlaylistClick = wrapAction(onRemoveFromPlaylistClick, onDismiss),
            onAddToQueueClick = wrapAction(onAddToQueueClick, onDismiss),
            onGoToAlbumClick = wrapAction(onGoToAlbumClick, onDismiss),
            onGoToArtistClick = wrapAction(onGoToArtistClick, onDismiss),
        )
    }
}

private fun wrapAction(
    action: (() -> Unit)?,
    onDismiss: () -> Unit,
): (() -> Unit)? = action?.let { callback ->
    {
        callback()
        onDismiss()
    }
}
