package com.shokhrukhyusupov.music.core.ui.component.trackactions

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.rounded.PeopleOutline
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow

import com.shokhrukhyusupov.music.R
import com.shokhrukhyusupov.music.core.ui.component.track.TrackCover
import com.shokhrukhyusupov.music.core.ui.theme.dimensions

@Composable
fun TrackActionsSheetContent(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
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
    val dimensions = MaterialTheme.dimensions
    val colors = MaterialTheme.colorScheme

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = dimensions.paddingSmall),
    ) {
        TrackActionsHeader(
            title = title,
            subtitle = subtitle,
            coverUrl = coverUrl,
        )

        HorizontalDivider(
            modifier = Modifier.padding(top = dimensions.spacingSmall),
            color = colors.outlineVariant,
        )

        onFavoriteClick?.let {
            TrackActionRow(
                icon = if (favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                label = stringResource(if (favorite) R.string.unfavorite else R.string.favorite),
                onClick = it,
            )
        }

        onShareClick?.let {
            TrackActionRow(
                icon = Icons.Rounded.Share,
                label = stringResource(R.string.track_action_share),
                onClick = it,
            )
        }

        onAddToPlaylistClick?.let {
            TrackActionRow(
                icon = Icons.Default.AddCircleOutline,
                label = stringResource(R.string.track_action_add_to_playlist),
                onClick = it,
            )
        }

        onRemoveFromPlaylistClick?.let {
            TrackActionRow(
                icon = Icons.Rounded.RemoveCircleOutline,
                label = stringResource(R.string.track_action_remove_from_playlist),
                onClick = it,
            )
        }

        onAddToQueueClick?.let {
            TrackActionRow(
                icon = Icons.AutoMirrored.Rounded.QueueMusic,
                label = stringResource(R.string.track_action_add_to_queue),
                onClick = it,
            )
        }

        onGoToAlbumClick?.let {
            TrackActionRow(
                icon = Icons.Outlined.Album,
                label = stringResource(R.string.track_action_go_to_album),
                onClick = it,
            )
        }

        onGoToArtistClick?.let {
            TrackActionRow(
                icon = Icons.Rounded.PeopleOutline,
                label = stringResource(R.string.track_action_go_to_artist),
                onClick = it,
            )
        }
    }
}

@Composable
private fun TrackActionsHeader(
    title: String,
    subtitle: String,
    coverUrl: String?,
    modifier: Modifier = Modifier,
) {
    val dimensions = MaterialTheme.dimensions
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                horizontal = dimensions.screenPadding,
                vertical = dimensions.paddingSmall,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimensions.screenPadding),
    ) {
        TrackCover(
            coverUrl = coverUrl,
            contentDescription = title,
            modifier = Modifier.size(dimensions.trackCoverMedium),
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(dimensions.paddingExtraSmall),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TrackActionRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dims = MaterialTheme.dimensions

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(
                role = Role.Button,
                onClick = onClick,
            )
            .padding(
                horizontal = dims.screenPadding,
                vertical = dims.paddingMedium,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dims.screenPadding),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(dims.iconAction),
        )

        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}