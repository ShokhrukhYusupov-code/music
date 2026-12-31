package com.shokhrukhyusupov.music.presentation.track

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shokhrukhyusupov.music.R
import com.shokhrukhyusupov.music.core.ui.component.trackactions.TrackActionsBottomSheet
import com.shokhrukhyusupov.music.data.datasource.local.DeviceMusic
import com.shokhrukhyusupov.music.domain.model.Playlist
import com.shokhrukhyusupov.music.domain.model.TrackSource
import com.shokhrukhyusupov.music.domain.repository.PlaylistRepository
import com.shokhrukhyusupov.music.playback.PlaybackController
import com.shokhrukhyusupov.music.presentation.model.TrackUiModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TrackMenuViewModel @Inject constructor(
    val playlists: PlaylistRepository,
    val device: DeviceMusic,
    val player: PlaybackController,
) : ViewModel()

// One sheet per screen. Lazy rows don't own dialogs that disappear when the row scrolls away.
@Composable
fun rememberTrackMenu(
    onRemove: ((String) -> Unit)? = null,
    allowAdd: Boolean = true,
): (TrackUiModel) -> Unit {
    var selected by remember { mutableStateOf<TrackUiModel?>(null) }
    var adding by remember { mutableStateOf<TrackUiModel?>(null) }
    val context = LocalContext.current
    selected?.let { item ->
        val model = hiltViewModel<TrackMenuViewModel>()
        val history by model.device.history.collectAsStateWithLifecycle(emptyMap())
        val id = item.track.id
        TrackActionsBottomSheet(
            title = item.track.title,
            subtitle = item.artistName,
            coverUrl = item.track.coverUrl,
            onDismiss = { selected = null },
            favorite = history[id]?.favorite == true,
            onFavoriteClick = if (item.track.source == TrackSource.REMOTE) null else {
                { model.device.updateListening(id, favorite = true) }
            },
            onAddToPlaylistClick = if (allowAdd) ({ adding = item }) else null,
            onRemoveFromPlaylistClick = onRemove?.let { remove -> { remove(id) } },
            onAddToQueueClick = {
                model.player.enqueue(item)
                Toast.makeText(context, R.string.queue_added, Toast.LENGTH_SHORT).show()
            },
        )
    }
    adding?.let { item ->
        PlaylistPicker(item, hiltViewModel<TrackMenuViewModel>().playlists) { adding = null }
    }
    return remember { { selected = it } }
}

@Composable
private fun PlaylistPicker(item: TrackUiModel, repository: PlaylistRepository, close: () -> Unit) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var entries by remember { mutableStateOf<List<Playlist>?>(null) }
    var failed by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    LaunchedEffect(item.track.id) {
        repository.getLibraryEntries().onSuccess { entries = it }.onFailure { failed = true }
    }
    AlertDialog(
        onDismissRequest = { if (!busy) close() },
        title = { Text(stringResource(R.string.track_action_add_to_playlist)) },
        text = {
            val choices = entries
            when {
                failed -> Text(stringResource(R.string.playlist_add_error))
                choices == null -> CircularProgressIndicator()
                choices.isEmpty() -> Text(stringResource(R.string.create_playlist_first))
                else -> LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    items(choices, key = { it.id }) { playlist ->
                        val addedMessage = stringResource(R.string.track_playlist_added, playlist.title)
                        Text(
                            playlist.title,
                            Modifier.fillMaxWidth().clickable(enabled = !busy) {
                                busy = true
                                scope.launch {
                                    val result = repository.addTracksToPlaylist(playlist.id, setOf(item.track.id))
                                    busy = false
                                    if (result.isSuccess) {
                                        Toast.makeText(context, addedMessage, Toast.LENGTH_SHORT).show()
                                        close()
                                    } else failed = true
                                }
                            }.padding(vertical = 16.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = close, enabled = !busy) { Text(stringResource(android.R.string.cancel)) }
        },
    )
}
