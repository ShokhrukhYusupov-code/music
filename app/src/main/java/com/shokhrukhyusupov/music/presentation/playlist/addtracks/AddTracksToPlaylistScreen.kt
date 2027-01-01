package com.shokhrukhyusupov.music.presentation.playlist.addtracks

import com.shokhrukhyusupov.music.presentation.track.rememberTrackMenu
import com.shokhrukhyusupov.music.core.ui.component.track.TrackRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.ui.res.stringResource
import com.shokhrukhyusupov.music.R
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.shokhrukhyusupov.music.core.ui.component.AppScaffold
import com.shokhrukhyusupov.music.core.ui.theme.dimensions
import com.shokhrukhyusupov.music.presentation.model.TrackUiModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTracksToPlaylistScreen(
    tracks: List<TrackUiModel>,
    playlistTrackIds: Set<String>,
    selectedTrackIds: Set<String>,
    searchQuery: String,
    isLoading: Boolean,
    loadError: Int?,
    onRetry: () -> Unit,
    isAdding: Boolean,
    snackbarHostState: SnackbarHostState,
    onBackClick: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleTrackSelection: (String) -> Unit,
    onConfirmClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val openMenu = rememberTrackMenu(allowAdd = false)
    val filteredTracks = androidx.compose.runtime.produceState(tracks, tracks, searchQuery) {
        val query = searchQuery.trim()
        value = if (query.isEmpty()) tracks else kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            tracks.filter { item ->
                item.track.title.contains(query, ignoreCase = true) ||
                    item.artistName.contains(query, ignoreCase = true)
            }
        }
    }.value

    AppScaffold(
        modifier = modifier.fillMaxSize().navigationBarsPadding().imePadding(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.playlist_add_tracks)) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_navigate_back),
                        )
                    }
                },
            )
        },
        floatingActionButton = {
            if (selectedTrackIds.isNotEmpty()) {
                FloatingActionButton(
                    onClick = { if (!isAdding) onConfirmClick() },
                ) {
                    if (isAdding) {
                        CircularProgressIndicator()
                    } else {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = stringResource(R.string.add_selected, selectedTrackIds.size),
                        )
                    }
                }
            }
        },
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                singleLine = true,
                placeholder = { Text(stringResource(R.string.track_search)) },
                leadingIcon = {
                    Icon(Icons.Default.Search, contentDescription = null)
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(Icons.Default.Clear, contentDescription = stringResource(R.string.queue_clear))
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MaterialTheme.dimensions.paddingMedium),
            )

            when {
                isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }

                loadError != null -> com.shokhrukhyusupov.music.core.ui.component.EmptyState(
                    message = stringResource(loadError),
                    actionLabel = stringResource(R.string.library_retry),
                    onAction = onRetry,
                    modifier = Modifier.fillMaxSize(),
                )

                filteredTracks.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.no_results),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                else -> {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(
                            items = filteredTracks,
                            key = { it.track.id },
                        ) { item ->
                            val trackId = item.track.id
                            val alreadyInPlaylist = trackId in playlistTrackIds
                            val isSelected = trackId in selectedTrackIds

                            TrackRow(
                                title = item.track.title,
                                subtitle = item.artistName,
                                coverUrl = item.track.coverUrl,
                                enabled = !alreadyInPlaylist && !isAdding,
                                onClick = { onToggleTrackSelection(trackId) },
                                onMoreClick = { openMenu(item) },
                                leading = {
                                    Checkbox(
                                        checked = alreadyInPlaylist || isSelected,
                                        enabled = !alreadyInPlaylist && !isAdding,
                                        onCheckedChange = null,
                                    )
                                },
                                trailing = {
                                    if (alreadyInPlaylist) {
                                        Text(stringResource(R.string.already_added), style = MaterialTheme.typography.labelSmall)
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
