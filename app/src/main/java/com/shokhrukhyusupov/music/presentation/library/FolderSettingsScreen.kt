package com.shokhrukhyusupov.music.presentation.library

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shokhrukhyusupov.music.R
import com.shokhrukhyusupov.music.domain.model.LibraryFolder
import com.shokhrukhyusupov.music.core.ui.component.track.TrackRow
import com.shokhrukhyusupov.music.presentation.model.TrackUiModel
import com.shokhrukhyusupov.music.presentation.home.HomeTab
import com.shokhrukhyusupov.music.domain.model.Playlist
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.util.UUID

private val SelectedIdsSaver = listSaver<Set<String>, String>(
    save = { it.toList() },
    restore = { it.toSet() },
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FolderSettingsScreen(
    initial: LibraryFolder?,
    folders: List<LibraryFolder>,
    playlists: List<Playlist> = emptyList(),
    tracks: List<TrackUiModel>? = null,
    onDismiss: () -> Unit,
    onCommit: suspend (LibraryFolder) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var name by rememberSaveable { mutableStateOf(initial?.name.orEmpty()) }
    var selected by rememberSaveable(stateSaver = SelectedIdsSaver) {
        mutableStateOf(initial?.itemIds.orEmpty())
    }
    var saving by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val title = name.trim()
    val reserved = if (tracks == null) LibraryTab.entries.map { stringResource(it.label) }
        else HomeTab.entries.map { stringResource(it.label) }
    var query by rememberSaveable { mutableStateOf("") }
    val matches = remember(tracks, query) {
        val term = query.trim()
        tracks?.filter { it.track.title.contains(term, true) || it.artistName.contains(term, true) }.orEmpty()
    }
    val duplicate = reserved.any { it.equals(title, true) } ||
        folders.any { it.id != initial?.id && it.name.equals(title, true) }
    BackHandler(enabled = saving) {}
    Scaffold(
        modifier = Modifier.imePadding(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (initial == null) R.string.folder_new else R.string.folder_edit)) },
                navigationIcon = {
                    IconButton(onClick = onDismiss, enabled = !saving) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.cd_navigate_back))
                    }
                },
                actions = {
                    TextButton(
                        enabled = !saving && title.isNotEmpty() && !duplicate,
                        onClick = {
                            saving = true
                            scope.launch {
                                try {
                                    onCommit(LibraryFolder(initial?.id ?: UUID.randomUUID().toString(), title, selected))
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (_: Exception) {
                                    failed = true
                                    saving = false
                                }
                            }
                        },
                    ) { Text(stringResource(R.string.folder_save)) }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = name,
                    onValueChange = { if (it.length <= 32) name = it },
                    label = { Text(stringResource(R.string.folder_name)) },
                    singleLine = true,
                    isError = duplicate,
                    enabled = !saving,
                )
                if (duplicate) Text(stringResource(R.string.folder_duplicate), color = MaterialTheme.colorScheme.error)
                if (failed) Text(stringResource(R.string.folder_error), color = MaterialTheme.colorScheme.error)
            }
            item {
                Text(
                    stringResource(if (tracks == null) R.string.folder_count else R.string.home_filter_count, selected.size),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            if (tracks != null) {
                item {
                    OutlinedTextField(
                        value = query, onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth(), singleLine = true,
                        label = { Text(stringResource(R.string.search)) },
                    )
                }
                if (matches.isEmpty()) item { Text(stringResource(R.string.no_results)) }
                items(matches, key = { it.track.id }) { item ->
                    val id = item.track.id
                    val checked = id in selected
                    TrackRow(
                        title = item.track.title,
                        subtitle = item.artistName,
                        coverUrl = item.track.coverUrl,
                        enabled = !saving,
                        onClick = { selected = if (checked) selected - id else selected + id },
                        trailing = { Checkbox(checked, onCheckedChange = null) },
                    )
                }
            } else if (playlists.isEmpty()) item { Text(stringResource(R.string.library_empty)) }
            items(playlists, key = { it.id }) { item ->
                val checked = item.id in selected
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        .toggleable(checked, enabled = !saving, role = Role.Checkbox) { add ->
                            selected = if (add) selected + item.id else selected - item.id
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Checkbox(checked, onCheckedChange = null)
                    Text(item.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
