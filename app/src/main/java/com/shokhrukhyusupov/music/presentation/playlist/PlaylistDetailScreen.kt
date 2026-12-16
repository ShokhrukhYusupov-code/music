package com.shokhrukhyusupov.music.presentation.playlist

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

import com.shokhrukhyusupov.music.core.ui.component.track.TrackRow
import com.shokhrukhyusupov.music.core.ui.component.trackactions.TrackActionsBottomSheet
import com.shokhrukhyusupov.music.domain.model.Track
import com.shokhrukhyusupov.music.presentation.playlist.model.PlaylistTrackUiModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistDetailScreen(
    uiState: PlaylistDetailUiState,
    onBackClick: () -> Unit,
    onRetry: () -> Unit,
    onShowAddTrackDialog: (Boolean) -> Unit,
    onAddTrack: (String) -> Unit,
    onRemoveTrack: (String) -> Unit,
    onPlayAll: () -> Unit,
    onTrackClick: (Track) -> Unit,
    onConsumeError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val successState = uiState as? PlaylistDetailUiState.Success
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val collapseFraction = scrollBehavior.state.collapsedFraction

    LaunchedEffect(successState?.errorMessage) {
        val message = successState?.errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message = message)
        onConsumeError()
    }

    val playlistTitle = successState?.playlist?.title ?: "Плейлист"

    var selectedTrack by remember {
        mutableStateOf<PlaylistTrackUiModel?>(null)
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            LargeTopAppBar(
                title = {
                    Text(
                        text = playlistTitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Назад",
                        )
                    }
                },
                actions = {
                    if (successState != null) {
                        IconButton(onClick = { onShowAddTrackDialog(true) }) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Добавить трек",
                            )
                        }
                    }
                },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.largeTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
            )
        },
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
        ) {
            when (uiState) {
                is PlaylistDetailUiState.Loading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }

                is PlaylistDetailUiState.Error -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(text = uiState.message, color = MaterialTheme.colorScheme.error)
                        Button(onClick = onRetry) {
                            Text("Повторить")
                        }
                    }
                }

                is PlaylistDetailUiState.Success -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        item {
                            SpotifyPlaylistHeader(
                                playlistTitle = uiState.playlist.title,
                                playlistDescription = uiState.playlist.description,
                                coverUri = uiState.playlist.coverUri,
                                tracksCount = uiState.tracks.size,
                                collapseFraction = collapseFraction,
                                onPlayAll = onPlayAll,
                            )
                        }

                        if (uiState.tracks.isEmpty()) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 32.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "В плейлисте пока нет треков",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        } else {
                            itemsIndexed(
                                items = uiState.tracks,
                                key = { _, item -> item.track.id },
                            ) { index, item ->
                                val track = item.track
                                val isCurrentTrack = track.id == uiState.currentTrackId

                                TrackRow(
                                    trackNumber = index + 1,
                                    title = track.title,
                                    subtitle = item.artistName,
                                    coverUrl = track.coverUrl,
                                    isPlaying = isCurrentTrack && uiState.isPlaying,
                                    onClick = {
                                        onTrackClick(track)
                                    },
                                    onMoreClick = {
                                        selectedTrack = item
                                    },
                                )
                            }
                        }
                    }

                    if (uiState.isAddTrackDialogVisible) {
                        AlertDialog(
                            onDismissRequest = { onShowAddTrackDialog(false) },
                            title = { Text("Добавить трек") },
                            text = {
                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.heightIn(max = 320.dp),
                                ) {
                                    items(uiState.availableTracks, key = { it.id }) { track ->
                                        val alreadyInPlaylist =
                                            uiState.tracks.any { it.track.id == track.id }

                                        ListItem(
                                            headlineContent = { Text(track.title) },
                                            supportingContent = { Text(track.artistId) },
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
                                                .clickable(enabled = !alreadyInPlaylist) {
                                                    onAddTrack(track.id)
                                                },
                                        )
                                    }
                                }
                            },
                            confirmButton = {
                                TextButton(onClick = { onShowAddTrackDialog(false) }) {
                                    Text("Закрыть")
                                }
                            },
                        )
                    }
                }
            }
        }
    }

    selectedTrack?.let { item ->
        val track = item.track

        TrackActionsBottomSheet(
            title = track.title,
            subtitle = item.artistName,
            coverUrl = track.coverUrl,
            onDismiss = {
                selectedTrack = null
            },
            onRemoveFromPlaylistClick = {
                onRemoveTrack(track.id)
            },
        )
    }
}

@Composable
private fun SpotifyPlaylistHeader(
    playlistTitle: String,
    playlistDescription: String?,
    coverUri: String?,
    tracksCount: Int,
    collapseFraction: Float,
    onPlayAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val coverScale = (1f - 0.12f * collapseFraction).coerceIn(0.85f, 1f)
    val coverAlpha = (1f - 0.35f * collapseFraction).coerceIn(0.55f, 1f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
                        MaterialTheme.colorScheme.surfaceContainerLow,
                    ),
                ),
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(168.dp)
                .align(Alignment.CenterHorizontally)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            if (!coverUri.isNullOrBlank()) {
                AsyncImage(
                    model = coverUri,
                    contentDescription = playlistTitle,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding((168.dp * (1f - coverScale)) / 2f),
                    contentScale = ContentScale.Crop,
                    alpha = coverAlpha,
                )
            } else {
                Text(
                    text = playlistTitle.take(1).uppercase(),
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (!playlistDescription.isNullOrBlank()) {
                Text(
                    text = playlistDescription,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = "Треков: $tracksCount",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        if (tracksCount > 0) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilledIconButton(
                    onClick = onPlayAll,
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Воспроизвести плейлист",
                    )
                }
            }
        }
    }
}