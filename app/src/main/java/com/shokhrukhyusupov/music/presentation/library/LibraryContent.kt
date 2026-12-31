package com.shokhrukhyusupov.music.presentation.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import com.shokhrukhyusupov.music.core.ui.component.EmptyState
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.shokhrukhyusupov.music.R
import com.shokhrukhyusupov.music.domain.model.Playlist
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.shokhrukhyusupov.music.core.ui.component.PlaylistRow


@Composable
internal fun LibraryLoading(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
internal fun LibraryError(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(text = message, color = MaterialTheme.colorScheme.error)
            Button(onClick = onRetry) { Text(stringResource(R.string.library_retry)) }
        }
    }
}

@Composable
internal fun LibraryPlaylists(
    playlists: List<Playlist>,
    emptyText: String,
    emptyAction: String,
    onEmptyAction: () -> Unit,
    listState: LazyListState,
    contentPadding: PaddingValues,
    onPlaylistClick: (String) -> Unit,
    onMoreClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (playlists.isEmpty()) {
        EmptyState(
            message = emptyText,
            actionLabel = emptyAction,
            onAction = onEmptyAction,
            modifier = modifier.fillMaxSize().padding(contentPadding),
        )
        return
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        items(playlists, key = { it.id }) { playlist ->
            PlaylistRow(
                title = playlist.title,
                description = playlist.description,
                coverUri = playlist.coverUri,
                onClick = { onPlaylistClick(playlist.id) },
                onMoreClick = { onMoreClick(playlist.id) },
            )
        }
    }
}
