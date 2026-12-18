package com.shokhrukhyusupov.music.presentation.playlist.addtracks

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
    isAdding: Boolean,
    snackbarHostState: SnackbarHostState,
    onBackClick: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleTrackSelection: (String) -> Unit,
    onConfirmClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val filteredTracks = remember(tracks, searchQuery) {
        val query = searchQuery.trim()
        if (query.isEmpty()) {
            tracks
        } else {
            tracks.filter { item ->
                item.track.title.contains(query, ignoreCase = true) ||
                        item.artistName.contains(query, ignoreCase = true)
            }
        }
    }

    AppScaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Добавить треки") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Назад",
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
                            contentDescription = "Добавить выбранные (${selectedTrackIds.size})",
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
                placeholder = { Text("Поиск по треку или артисту") },
                leadingIcon = {
                    Icon(Icons.Default.Search, contentDescription = null)
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Очистить")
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

                filteredTracks.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Треки не найдены",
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

                            ListItem(
                                headlineContent = { Text(item.track.title) },
                                supportingContent = { Text(item.artistName) },
                                leadingContent = {
                                    Checkbox(
                                        checked = alreadyInPlaylist || isSelected,
                                        enabled = !alreadyInPlaylist && !isAdding,
                                        onCheckedChange = { onToggleTrackSelection(trackId) },
                                    )
                                },
                                trailingContent = {
                                    if (alreadyInPlaylist) {
                                        Text(
                                            text = "Добавлен",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = !alreadyInPlaylist && !isAdding) {
                                        onToggleTrackSelection(trackId)
                                    },
                            )
                        }
                    }
                }
            }
        }
    }
}
