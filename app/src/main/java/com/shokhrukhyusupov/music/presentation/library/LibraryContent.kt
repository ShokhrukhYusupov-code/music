package com.shokhrukhyusupov.music.presentation.library

import com.shokhrukhyusupov.music.core.ui.component.LocalFilesCover
import androidx.compose.runtime.remember
import androidx.compose.runtime.produceState
import androidx.compose.runtime.getValue
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.StateFlow
import com.shokhrukhyusupov.music.core.ui.component.ArtistAvatar
import com.shokhrukhyusupov.music.core.ui.component.FolderCover
import com.shokhrukhyusupov.music.core.ui.component.DownloadsCover
import com.shokhrukhyusupov.music.core.ui.component.MixCover
import androidx.compose.ui.res.stringArrayResource
import com.shokhrukhyusupov.music.data.datasource.local.DeviceCatalog
import com.shokhrukhyusupov.music.domain.model.LibraryFolder
import com.shokhrukhyusupov.music.domain.model.Mix
import com.shokhrukhyusupov.music.domain.model.Listening
import com.shokhrukhyusupov.music.domain.model.FAVORITES_ID
import com.shokhrukhyusupov.music.core.ui.component.FavoritesCover
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import com.shokhrukhyusupov.music.core.ui.component.EmptyState
import androidx.compose.foundation.layout.size
import androidx.compose.ui.res.pluralStringResource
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
    filters: List<String>,
    activeFolders: List<LibraryFolder>,
    catalog: DeviceCatalog,
    artistAvatars: StateFlow<Map<String, String>>,
    history: Map<String, Listening>,
    playlists: List<Playlist>,
    openGroup: (LibraryTab, String) -> Unit,
    onEmptyAction: () -> Unit,
    listState: LazyListState,
    contentPadding: PaddingValues,
    onPlaylistClick: (String) -> Unit,
    onMoreClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val showBuiltIns = filters.isEmpty() || LibraryTab.PLAYLISTS.name in filters
    val visible = remember(playlists, activeFolders, showBuiltIns) {
        if (showBuiltIns) playlists
        else playlists.filter { playlist -> activeFolders.any { playlist.id in it.itemIds } }
    }
    val singleFilter = filters.singleOrNull()
    val singleFolder = singleFilter != null && activeFolders.isNotEmpty()
    val unknown = stringResource(R.string.device_unknown)
    val mixes = stringArrayResource(R.array.device_mix_names).toList()
    val downloads = stringResource(R.string.tab_downloaded)
    val hidden = catalog.options.hiddenTabs
    val tracks = catalog.tracks
    val index by androidx.compose.runtime.key(tracks, unknown, downloads) {
        produceState<DevicePlaylistIndex?>(null) {
            value = withContext(Dispatchers.Default) { DevicePlaylistIndex(tracks, unknown, downloads) }
        }
    }
    val ready = index ?: return
    val includeMixes = LibraryTab.MIXES.name !in hidden &&
        (filters.isEmpty() || LibraryTab.MIXES.name in filters)
    val projection by androidx.compose.runtime.key(ready) {
        produceState<Pair<List<DevicePlaylist>, Int>?>(null, history, mixes, includeMixes) {
            value = withContext(Dispatchers.Default) { ready.project(history, mixes, includeMixes) }
        }
    }
    val (allGroups, favoriteCount) = projection ?: return
    val groups = androidx.compose.runtime.remember(allGroups, filters, hidden) {
        allGroups.visibleGroups(filters, hidden)
    }
    if (!showBuiltIns && visible.isEmpty() && groups.isEmpty()) {
        EmptyState(
            message = stringResource(when {
                singleFolder -> R.string.folder_empty
                singleFilter == LibraryTab.DOWNLOADED.name -> R.string.no_downloads
                else -> R.string.no_results
            }),
            actionLabel = stringResource(when {
                !singleFolder -> R.string.clear_filter
                playlists.isEmpty() -> R.string.create_playlist
                else -> R.string.folder_add_playlists
            }),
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
        if (showBuiltIns) item(key = FAVORITES_ID) {
            PlaylistRow(
                title = stringResource(R.string.device_favorites),
                description = pluralStringResource(R.plurals.playlist_tracks_count, favoriteCount, favoriteCount),
                coverUri = null,
                onClick = { onPlaylistClick(FAVORITES_ID) },
                onMoreClick = null,
                cover = { FavoritesCover(Modifier.size(56.dp)) },
            )
        }
        if (showBuiltIns) item(key = "builtin:local") {
            val count = catalog.tracks.size
            PlaylistRow(
                title = stringResource(R.string.local_files),
                description = if (catalog.allowed) pluralStringResource(R.plurals.playlist_tracks_count, count, count)
                    else stringResource(R.string.audio_allow),
                coverUri = null,
                onClick = { openGroup(LibraryTab.PLAYLISTS, "builtin:local") },
                onMoreClick = null,
                cover = { LocalFilesCover(Modifier.size(56.dp)) },
            )
        }
        items(visible, key = { it.id }) { playlist ->
            PlaylistRow(
                title = playlist.title,
                description = playlist.description,
                coverUri = playlist.coverUri,
                onClick = { onPlaylistClick(playlist.id) },
                onMoreClick = { onMoreClick(playlist.id) },
            )
        }
        items(groups, key = { "group:${it.type.name}:${it.id}" }) { group ->
            PlaylistRow(
                title = group.title,
                subtitlePrefix = stringResource(group.type.label),
                description = pluralStringResource(R.plurals.playlist_tracks_count, group.count, group.count),
                coverUri = group.cover,
                cover = when (group.type) {
                    LibraryTab.MIXES -> ({ MixCover(Mix.valueOf(group.id), Modifier.size(60.dp)) })
                    LibraryTab.DOWNLOADED -> ({ DownloadsCover(Modifier.size(60.dp)) })
                    LibraryTab.FOLDERS -> ({ FolderCover(Modifier.size(60.dp)) })
                    LibraryTab.ARTISTS -> ({
                        val avatars = artistAvatars.collectAsStateWithLifecycle().value
                        ArtistAvatar(avatars[group.id.trim().lowercase()], Modifier.size(60.dp))
                    })
                    else -> null
                },
                onClick = { openGroup(group.type, group.id) },
                onMoreClick = null,
            )
        }
    }
}
