package com.shokhrukhyusupov.music.presentation.device

import android.content.Intent
import android.provider.Settings
import com.shokhrukhyusupov.music.presentation.track.rememberTrackMenu
import com.shokhrukhyusupov.music.core.ui.component.track.TrackRow
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.shokhrukhyusupov.music.core.navigation.MusicNavHost
import com.shokhrukhyusupov.music.presentation.model.TrackUiModel
import kotlinx.serialization.Serializable
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.shokhrukhyusupov.music.R
import com.shokhrukhyusupov.music.core.ui.component.EmptyState
import com.shokhrukhyusupov.music.domain.model.*
import com.shokhrukhyusupov.music.presentation.library.LibraryTab

@Composable
fun DeviceBrowser(
    tab: LibraryTab,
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
            else -> key(tab) {
                if (tab in groupTabs) {
                    val nav = rememberNavController()
                    MusicNavHost(nav, GroupList, Modifier.fillMaxSize()) {
                        composable<GroupList> {
                            Column {
                                BrowserContent(tab, catalog.tracks, history, model,
                                    openGroup = { nav.navigate(GroupTracks(it)) { launchSingleTop = true } })
                            }
                        }
                        composable<GroupTracks> { entry ->
                            Column {
                                BrowserContent(tab, catalog.tracks, history, model,
                                    group = entry.toRoute<GroupTracks>().id, back = { nav.popBackStack() })
                            }
                        }
                    }
                } else BrowserContent(tab, catalog.tracks, history, model)
            }
        }
    }
}

private val groupTabs = setOf(LibraryTab.ARTISTS, LibraryTab.ALBUMS, LibraryTab.FOLDERS, LibraryTab.MIXES)
@Serializable private data object GroupList
@Serializable private data class GroupTracks(val id: String)

@Composable
private fun BrowserContent(
    tab: LibraryTab,
    tracks: List<Track>,
    history: Map<String, Listening>,
    model: DeviceMusicViewModel,
    group: String? = null,
    openGroup: (String) -> Unit = {},
    back: () -> Unit = {},
) {
    var query by rememberSaveable { mutableStateOf("") }
    var sort by rememberSaveable { mutableIntStateOf(0) }
    var showSort by remember { mutableStateOf(false) }
    val unknown = stringResource(R.string.device_unknown)
    val mixNames = androidx.compose.ui.res.stringArrayResource(R.array.device_mix_names).toList()
    val grouped = tab in groupTabs
    val groups = remember(tab, tracks, unknown, mixNames) {
        when (tab) {
            LibraryTab.ARTISTS -> tracks.groupBy { it.artistName ?: unknown }
            LibraryTab.ALBUMS -> tracks.groupBy { it.albumId }
            LibraryTab.FOLDERS -> tracks.groupBy { it.folder }
            LibraryTab.MIXES -> mixNames.associateWith { emptyList<Track>() }
            else -> emptyMap()
        }
    }
    val selected = group
    fun labelFor(id: String) = if (tab == LibraryTab.ALBUMS) groups[id]?.firstOrNull()?.albumName ?: unknown else id
    if (selected != null) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = back) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.cd_navigate_back))
            }
            Text(labelFor(selected), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
    val sortLabels = androidx.compose.ui.res.stringArrayResource(R.array.device_sort)
    Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = query, onValueChange = { query = it }, singleLine = true,
            placeholder = { Text(stringResource(R.string.search)) },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            modifier = Modifier.weight(1f),
        )
        if (!grouped || selected != null) Box {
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
    if (grouped && selected == null) {
        val keys = groups.keys.filter { labelFor(it).contains(query.trim(), true) }
        if (keys.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(if (tab == LibraryTab.ALBUMS && query.isBlank()) R.string.no_albums else R.string.no_results))
            }
        }
        LazyColumn {
            items(if (tab == LibraryTab.MIXES) keys else keys.sortedBy { labelFor(it).lowercase() }, key = { it }) { label ->
                val members = groups.getValue(label)
                ListItem(
                    headlineContent = { Text(labelFor(label), maxLines = 2, overflow = TextOverflow.Ellipsis) },
                    leadingContent = { Artwork(members.firstOrNull()) },
                    trailingContent = { if (members.isNotEmpty()) Text(members.size.toString()) },
                    modifier = Modifier.clickable { openGroup(label) },
                )
            }
        }
        return
    }
    val rows = remember(tracks, tab, history, selected, query, sort, mixNames) {
        val list = when (tab) {
            LibraryTab.MIXES -> tracks.mix(Mix.entries[mixNames.indexOf(selected) + 1], history, System.currentTimeMillis())
            LibraryTab.DOWNLOADED -> tracks.filter { it.source == TrackSource.DOWNLOADED }
            LibraryTab.FAVORITES -> tracks.filter { history[it.id]?.favorite == true }
            else -> if (selected == null) tracks else groups[selected].orEmpty()
        }
        val term = query.trim()
        val matches = if (term.isEmpty()) list else list.filter {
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
            Text(stringResource(when {
                tab == LibraryTab.DOWNLOADED && query.isBlank() -> R.string.no_downloads
                tab == LibraryTab.FAVORITES && query.isBlank() -> R.string.no_favorites
                else -> R.string.no_results
            }))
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

@Composable
private fun Artwork(track: Track?) {
    Box(Modifier.size(48.dp).clip(MaterialTheme.shapes.small), contentAlignment = Alignment.Center) {
        Icon(Icons.Default.MusicNote, null, tint = MaterialTheme.colorScheme.primary)
        if (track?.coverUrl != null) AsyncImage(track.coverUrl, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
    }
}
