package com.shokhrukhyusupov.music.presentation.playlist

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.shokhrukhyusupov.music.R
import com.shokhrukhyusupov.music.core.ui.component.AppScaffold
import com.shokhrukhyusupov.music.core.ui.component.track.TrackRow
import com.shokhrukhyusupov.music.core.ui.component.trackactions.TrackActionsBottomSheet
import com.shokhrukhyusupov.music.core.ui.theme.dimensions
import com.shokhrukhyusupov.music.presentation.model.TrackUiModel

private const val SCROLL_TITLE_THRESHOLD_PX = 120
private val COVER_SIZE = 154.dp
private val COVER_PLACEHOLDER_ICON_SIZE = 44.dp
private val BUTTON_ICON_GAP = 6.dp

@Composable
fun PlaylistDetailScreen(
    modifier: Modifier = Modifier,
    title: String,
    coverUri: String? = null,
    tracks: List<TrackUiModel>,
    currentTrackId: String?,
    isPlaying: Boolean,
    snackbarHostState: SnackbarHostState,
    onBackClick: () -> Unit,
    onAddTracksClick: () -> Unit,
    onPlayAll: () -> Unit,
    onTrackClick: (TrackUiModel) -> Unit,
    onRemoveTrack: (String) -> Unit,
) {
    val listState = rememberLazyListState()
    val showCollapsedTitle by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 ||
                    listState.firstVisibleItemScrollOffset > SCROLL_TITLE_THRESHOLD_PX
        }
    }

    var selectedTrack by remember { mutableStateOf<TrackUiModel?>(null) }

    val dimensions = MaterialTheme.dimensions
    val density = LocalDensity.current
    var headerHeight by remember { mutableStateOf(0.dp) }

    AppScaffold(
        modifier = modifier
            .fillMaxSize()
            .background(color = MaterialTheme.colorScheme.surface),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            PlaylistTopBar(
                title = title,
                showTitle = showCollapsedTitle,
                canPlayAll = tracks.isNotEmpty(),
                onBackClick = onBackClick,
                onPlayAll = onPlayAll,
                onAddTracksClick = onAddTracksClick,
            )
        },
    ) { paddingValues ->
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val topPadding = paddingValues.calculateTopPadding()
            val bottomPadding = paddingValues.calculateBottomPadding() + dimensions.spacingLarge
            val emptyMinHeight = (maxHeight - topPadding - bottomPadding - headerHeight)
                .coerceAtLeast(0.dp)

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = topPadding,
                    bottom = bottomPadding,
                ),
            ) {
                item(key = "header") {
                    PlaylistHeroHeader(
                        title = title,
                        coverUrl = coverUri,
                        tracksCount = tracks.size,
                        hasTracks = tracks.isNotEmpty(),
                        onPlayAll = onPlayAll,
                        onAddTracksClick = onAddTracksClick,
                        modifier = Modifier.onSizeChanged { size ->
                            headerHeight = with(density) { size.height.toDp() }
                        },
                    )
                }

                if (tracks.isEmpty()) {
                    item(key = "empty") {
                        PlaylistEmptyState(
                            onAddTracksClick = onAddTracksClick,
                            minHeight = emptyMinHeight,
                        )
                    }
                } else {
                    playlistTrackItems(
                        tracks = tracks,
                        currentTrackId = currentTrackId,
                        isPlaying = isPlaying,
                        onTrackClick = onTrackClick,
                        onTrackMoreClick = { selectedTrack = it },
                    )
                }
            }
        }
    }

    selectedTrack?.let { item ->
        TrackActionsBottomSheet(
            title = item.track.title,
            subtitle = item.artistName,
            coverUrl = item.track.coverUrl,
            onDismiss = { selectedTrack = null },
            onRemoveFromPlaylistClick = {
                onRemoveTrack(item.track.id)
                selectedTrack = null
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlaylistTopBar(
    title: String,
    showTitle: Boolean,
    canPlayAll: Boolean,
    onBackClick: () -> Unit,
    onPlayAll: () -> Unit,
    onAddTracksClick: () -> Unit,
) {
    val targetContainerColor = if (showTitle) {
        MaterialTheme.colorScheme.surfaceContainerHighest
    } else {
        Color.Transparent
    }

    val animatedContainerColor by animateColorAsState(
        targetValue = targetContainerColor,
        label = "topBarContainerColor",
    )

    TopAppBar(
        title = {
            AnimatedVisibility(visible = showTitle) {
                Text(
                    text = title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        navigationIcon = {
            IconButton(onClick = onBackClick) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.cd_navigate_back),
                )
            }
        },
        actions = {
            AnimatedVisibility(visible = showTitle && canPlayAll) {
                IconButton(onClick = onPlayAll) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(R.string.playlist_play_all),
                    )
                }
            }
            AnimatedVisibility(visible = showTitle) {
                IconButton(onClick = onAddTracksClick) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = stringResource(R.string.playlist_add_tracks),
                    )
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = animatedContainerColor,
            scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        ),
    )
}

private fun LazyListScope.playlistTrackItems(
    tracks: List<TrackUiModel>,
    currentTrackId: String?,
    isPlaying: Boolean,
    onTrackClick: (TrackUiModel) -> Unit,
    onTrackMoreClick: (TrackUiModel) -> Unit,
) {
    itemsIndexed(
        items = tracks,
        key = { _, item -> item.track.id },
    ) { index, item ->
        val track = item.track

        TrackRow(
            trackNumber = index + 1,
            title = track.title,
            subtitle = item.artistName,
            coverUrl = track.coverUrl,
            isPlaying = track.id == currentTrackId && isPlaying,
            onClick = { onTrackClick(item) },
            onMoreClick = { onTrackMoreClick(item) },
        )
    }
}

@Composable
private fun PlaylistEmptyState(
    onAddTracksClick: () -> Unit,
    minHeight: Dp,
    modifier: Modifier = Modifier,
) {
    val dimensions = MaterialTheme.dimensions

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .padding(
                horizontal = dimensions.spacingLarge,
                vertical = dimensions.spacingLarge,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(dimensions.spacingMedium),
        ) {
            Text(
                text = stringResource(R.string.playlist_empty_tracks),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Button(onClick = onAddTracksClick) {
                Text(text = stringResource(R.string.playlist_add_tracks))
            }
        }
    }
}

@Composable
private fun PlaylistHeroHeader(
    title: String,
    coverUrl: String?,
    tracksCount: Int,
    hasTracks: Boolean,
    onPlayAll: () -> Unit,
    onAddTracksClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dimensions = MaterialTheme.dimensions

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                horizontal = dimensions.spacingMedium,
                vertical = dimensions.spacingMedium,
            ),
        verticalArrangement = Arrangement.spacedBy(dimensions.spacingMedium),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(dimensions.spacingMedium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PlaylistCover(
                title = title,
                coverUrl = coverUrl,
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = pluralStringResource(
                        id = R.plurals.playlist_tracks_count,
                        count = tracksCount,
                        tracksCount,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (hasTracks) {
            PlaylistHeroActions(
                onPlayAll = onPlayAll,
                onAddTracksClick = onAddTracksClick,
            )
        }
    }
}

@Composable
private fun PlaylistCover(
    title: String,
    coverUrl: String?,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.size(COVER_SIZE),
        shape = MaterialTheme.shapes.extraSmall,
        color = MaterialTheme.colorScheme.surfaceVariant,
        tonalElevation = 4.dp,
    ) {
        if (!coverUrl.isNullOrBlank()) {
            AsyncImage(
                model = coverUrl,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    modifier = Modifier.size(COVER_PLACEHOLDER_ICON_SIZE),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PlaylistHeroActions(
    onPlayAll: () -> Unit,
    onAddTracksClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dimensions = MaterialTheme.dimensions

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(dimensions.spacingSmall),
    ) {
        Button(
            onClick = onPlayAll,
            modifier = Modifier.weight(1f),
        ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
            Spacer(Modifier.width(BUTTON_ICON_GAP))
            Text(stringResource(R.string.playlist_play_all))
        }
        OutlinedButton(onClick = onAddTracksClick) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(Modifier.width(BUTTON_ICON_GAP))
            Text(stringResource(R.string.playlist_add_tracks))
        }
    }
}
