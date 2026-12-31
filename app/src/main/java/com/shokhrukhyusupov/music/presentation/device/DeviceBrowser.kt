package com.shokhrukhyusupov.music.presentation.device

import android.content.Intent
import com.shokhrukhyusupov.music.core.ui.component.ArtistAvatar
import com.shokhrukhyusupov.music.core.ui.component.FolderCover
import com.shokhrukhyusupov.music.core.ui.component.DownloadsCover
import com.shokhrukhyusupov.music.core.ui.component.MixCover
import com.shokhrukhyusupov.music.core.ui.component.LocalFilesCover
import com.shokhrukhyusupov.music.presentation.playlist.PlaylistDetailScreen
import android.provider.Settings
import com.shokhrukhyusupov.music.presentation.track.rememberTrackMenu
import com.shokhrukhyusupov.music.core.ui.component.track.TrackRow
import com.shokhrukhyusupov.music.presentation.model.TrackUiModel
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shokhrukhyusupov.music.R
import com.shokhrukhyusupov.music.core.ui.component.EmptyState
import com.shokhrukhyusupov.music.domain.model.*
import com.shokhrukhyusupov.music.presentation.library.LibraryTab

@Composable
fun DeviceBrowser(
    modifier: Modifier = Modifier,
    model: DeviceMusicViewModel = hiltViewModel(),
) {
    val music = model.music
    val catalog by music.catalog.collectAsStateWithLifecycle()
    val history by model.history.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var denied by rememberSaveable { mutableStateOf(false) }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        denied = !it
        music.refresh()
    }
    LifecycleResumeEffect(music) {
        music.refresh(false)
        onPauseOrDispose { }
    }
    Column(modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.device_music), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            if (catalog.allowed) IconButton(onClick = { music.refresh() }) {
                Icon(Icons.Default.Refresh, stringResource(R.string.device_refresh))
            }
        }
        if (catalog.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        when {
            catalog.failed -> EmptyState(stringResource(R.string.scan_failed), stringResource(R.string.library_retry),
                { music.refresh() }, Modifier.fillMaxSize())
            !catalog.allowed -> EmptyState(
                stringResource(R.string.audio_description),
                stringResource(if (denied) R.string.audio_app_settings else R.string.audio_allow),
                {
                    if (denied) context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        "package:${context.packageName}".toUri()))
                    else request.launch(music.permission)
                }, Modifier.fillMaxSize(),
            )
            catalog.tracks.isEmpty() && !catalog.loading -> EmptyState(
                stringResource(R.string.no_device_music), stringResource(R.string.device_refresh),
                { music.refresh() }, Modifier.fillMaxSize(),
            )
            else -> BrowserContent(catalog.tracks, history, model)
        }
    }
}

@Composable
internal fun DeviceGroupDetail(
    tab: LibraryTab,
    id: String,
    onBack: () -> Unit,
    model: DeviceMusicViewModel = hiltViewModel(),
) {
    val catalog by model.music.catalog.collectAsStateWithLifecycle()
    val history by model.history.collectAsStateWithLifecycle()
    val unknown = stringResource(R.string.device_unknown)
    val mixNames = androidx.compose.ui.res.stringArrayResource(R.array.device_mix_names)
    LifecycleResumeEffect(model) {
        model.music.refresh(false)
        onPauseOrDispose { }
    }
    if (!catalog.allowed || catalog.failed) {
        DeviceBrowser(Modifier.statusBarsPadding(), model)
        return
    }
    val members = remember(tab, id, catalog.tracks, history, unknown) {
        when (tab) {
            LibraryTab.PLAYLISTS -> catalog.tracks
            LibraryTab.DOWNLOADED -> catalog.tracks.filter { it.source == TrackSource.DOWNLOADED }
            LibraryTab.MIXES -> catalog.tracks.mix(Mix.valueOf(id), history, System.currentTimeMillis())
            else -> catalog.tracks.filter { it.groupId(tab, unknown) == id }
        }
    }
    val title = when (tab) {
        LibraryTab.PLAYLISTS -> stringResource(R.string.local_files)
        LibraryTab.DOWNLOADED -> stringResource(R.string.tab_downloaded)
        LibraryTab.MIXES -> mixNames[Mix.valueOf(id).ordinal - 1]
        LibraryTab.ALBUMS -> members.firstOrNull()?.albumName ?: unknown
        else -> id
    }
    val tracks = remember(members, unknown) {
        members.map { TrackUiModel(it, it.artistName ?: unknown) }
    }
    val state = model.player.state.collectAsStateWithLifecycle()
    val currentId by remember(state) { derivedStateOf { state.value.currentTrackId } }
    val playing by remember(state) { derivedStateOf { state.value.isPlaying } }
    val error by remember(state) { derivedStateOf { state.value.errorMessage } }
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(error) {
        error?.let {
            snackbar.showSnackbar(it)
            model.player.clearError()
        }
    }
    PlaylistDetailScreen(
        title = title,
        coverUri = members.firstOrNull()?.coverUrl,
        customCover = when (tab) {
            LibraryTab.PLAYLISTS -> ({ LocalFilesCover(it) })
            LibraryTab.MIXES -> ({ MixCover(Mix.valueOf(id), it) })
            LibraryTab.DOWNLOADED -> ({ DownloadsCover(it) })
            LibraryTab.FOLDERS -> ({ FolderCover(it) })
            LibraryTab.ARTISTS -> ({ modifier ->
                val avatars by model.artistAvatars.collectAsStateWithLifecycle()
                ArtistAvatar(avatars[id.trim().lowercase()], modifier)
            })
            else -> null
        },
        tracks = tracks,
        currentTrackId = currentId,
        isPlaying = playing,
        snackbarHostState = snackbar,
        onBackClick = onBack,
        onPlayAll = { model.player.playPlaylist(tracks) },
        onTrackClick = { model.player.onTrackUiClicked(it, tracks) },
        emptyMessage = stringResource(when (tab) {
            LibraryTab.DOWNLOADED -> R.string.no_downloads
            LibraryTab.PLAYLISTS -> R.string.no_device_music
            else -> R.string.no_results
        }),
        onAddTracksClick = null,
        onRemoveTrack = null,
    )
}

internal fun Track.groupId(tab: LibraryTab, unknown: String): String = when (tab) {
    LibraryTab.ARTISTS -> artistName ?: unknown
    LibraryTab.ALBUMS -> albumId
    LibraryTab.FOLDERS -> folder
    else -> error("Unsupported grouping: $tab")
}

@Composable
private fun BrowserContent(
    tracks: List<Track>,
    history: Map<String, Listening>,
    model: DeviceMusicViewModel,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var sort by rememberSaveable { mutableIntStateOf(0) }
    var showSort by remember { mutableStateOf(false) }
    val unknown = stringResource(R.string.device_unknown)
    val sortLabels = androidx.compose.ui.res.stringArrayResource(R.array.device_sort)
    Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = query, onValueChange = { query = it }, singleLine = true,
            placeholder = { Text(stringResource(R.string.search)) },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            modifier = Modifier.weight(1f),
        )
        Box {
            IconButton(onClick = { showSort = true }) {
                Icon(Icons.AutoMirrored.Filled.Sort, stringResource(R.string.device_sort))
            }
            DropdownMenu(expanded = showSort, onDismissRequest = { showSort = false }) {
                sortLabels.forEachIndexed { i, label ->
                    DropdownMenuItem(text = { Text(label) }, onClick = { sort = i; showSort = false })
                }
            }
        }
    }
    val rows = remember(tracks, query, sort) {
        val term = query.trim()
        val matches = if (term.isEmpty()) tracks else tracks.filter {
            it.title.contains(term, true) || it.artistName.orEmpty().contains(term, true) ||
                it.albumName.orEmpty().contains(term, true) || it.folder.contains(term, true)
        }
        when (sort) {
            1 -> matches.sortedBy { it.title.lowercase() }
            2 -> matches.sortedBy { it.artistName?.lowercase() }
            3 -> matches.sortedByDescending { it.added }
            4 -> matches.sortedByDescending { it.duration }
            else -> matches
        }
    }
    val openMenu = rememberTrackMenu()
    val state = model.player.state.collectAsStateWithLifecycle()
    val playback by remember(state) { derivedStateOf { (if (state.value.isPlaying) state.value.currentTrackId else null) to state.value.errorMessage } }
    playback.second?.let { message ->
        TextButton(onClick = model.player::clearError) { Text(message, color = MaterialTheme.colorScheme.error) }
    }
    if (rows.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.no_results))
        }
    }
    LazyColumn {
        items(rows, key = { it.id }) { song ->
            val favorite = history[song.id]?.favorite == true
            val active = playback.first == song.id
            TrackRow(
                title = song.title,
                subtitle = song.artistName ?: unknown,
                coverUrl = song.coverUrl,
                isPlaying = active,
                onClick = { model.play(song, rows, unknown) },
                onMoreClick = {
                    openMenu(TrackUiModel(song, song.artistName ?: unknown))
                },
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("%d:%02d".format(song.duration / 60000, song.duration / 1000 % 60),
                            style = MaterialTheme.typography.labelMedium)
                        IconButton(onClick = { model.music.updateListening(song.id, favorite = true) }) {
                            Icon(if (favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                stringResource(if (favorite) R.string.unfavorite else R.string.favorite),
                                tint = if (favorite) MaterialTheme.colorScheme.primary else LocalContentColor.current)
                        }
                    }
                },
            )
        }
    }
}
