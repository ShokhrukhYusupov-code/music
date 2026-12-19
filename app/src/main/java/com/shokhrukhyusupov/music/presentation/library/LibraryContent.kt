package com.shokhrukhyusupov.music.presentation.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.shokhrukhyusupov.music.core.ui.component.PlaylistRow

private const val LOAD_MORE_BUFFER = 3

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
            Button(onClick = onRetry) { Text("Повторить") }
        }
    }
}

@Composable
internal fun LibraryPlaylists(
    state: LibraryUiState.Success,
    tab: LibraryTab,
    listState: LazyListState,
    contentPadding: PaddingValues,
    onPlaylistClick: (String) -> Unit,
    onMoreClick: (String) -> Unit,
    onLoadMore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val playlists = remember(state.playlists, tab) { state.playlists.filterFor(tab) }
    val isPaged = tab == LibraryTab.PLAYLISTS

    if (playlists.isEmpty()) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(if (isPaged) "У вас пока нет плейлистов" else "Здесь пока пусто")
        }
        return
    }

    LoadMoreEffect(
        listState = listState,
        enabled = isPaged && !state.isLoadingMore && !state.endReached,
        onLoadMore = onLoadMore,
    )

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

        if (isPaged && state.isLoadingMore) {
            item(key = "loading_more") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(Modifier.size(24.dp))
                }
            }
        }
    }
}

/** Вызывает [onLoadMore], когда до конца списка остаётся не больше [LOAD_MORE_BUFFER] элементов. */
@Composable
private fun LoadMoreEffect(
    listState: LazyListState,
    enabled: Boolean,
    onLoadMore: () -> Unit,
) {
    val currentOnLoadMore by rememberUpdatedState(onLoadMore)

    val shouldLoadMore by remember(listState, enabled) {
        derivedStateOf {
            val info = listState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            enabled && info.totalItemsCount > 0 &&
                    lastVisible >= info.totalItemsCount - LOAD_MORE_BUFFER
        }
    }

    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) currentOnLoadMore()
    }
}