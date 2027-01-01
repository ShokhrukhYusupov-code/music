package com.shokhrukhyusupov.music.presentation.library

import com.shokhrukhyusupov.music.R
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shokhrukhyusupov.music.data.repository.LibraryFolderStore
import com.shokhrukhyusupov.music.domain.model.LibraryFolder
import com.shokhrukhyusupov.music.domain.repository.PlaylistRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.shokhrukhyusupov.music.presentation.model.TrackUiModel
import com.shokhrukhyusupov.music.domain.model.Track
import javax.inject.Inject

@HiltViewModel
class LibraryViewModel @Inject constructor(
    @dagger.hilt.android.qualifiers.ApplicationContext context: android.content.Context,
    private val strings: com.shokhrukhyusupov.music.core.locale.LocalStrings,
    private val playlistRepository: PlaylistRepository,
    private val folderStore: LibraryFolderStore,
    private val music: com.shokhrukhyusupov.music.data.datasource.local.DeviceMusic,
    private val player: com.shokhrukhyusupov.music.playback.PlaybackController,
    private val savedState: androidx.lifecycle.SavedStateHandle,
) : ViewModel() {
    private val _uiState = MutableStateFlow<LibraryUiState>(LibraryUiState.Loading)
    val uiState = _uiState.asStateFlow()

    private var loading: kotlinx.coroutines.Job? = null

    init { loadPlaylists() }

    fun loadPlaylists() {
        loading?.cancel()
        loading = viewModelScope.launch {
            _uiState.value = LibraryUiState.Loading
            try {
                val entries = playlistRepository.getLibraryEntries().getOrThrow()
                val ids = entries.mapTo(hashSetOf()) { it.id }
                val folders = folderStore.read().map { it.copy(itemIds = it.itemIds.intersect(ids)) }
                _uiState.value = LibraryUiState.Success(entries, folders, folderStore.readOrder(),
                    isCreateDialogVisible = savedState["createPlaylist"] ?: false)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = LibraryUiState.Error(strings[R.string.library_load_failed])
            }
        }
    }

    suspend fun changeFolder(folder: LibraryFolder, delete: Boolean) {
        val folders = folderStore.change(folder, delete)
        _uiState.update { if (it is LibraryUiState.Success) it.copy(folders = folders) else it }
    }

    fun reorderTabs(order: List<String>) {
        val current = _uiState.value as? LibraryUiState.Success ?: return
        _uiState.value = current.copy(order = order, orderError = false)
        viewModelScope.launch {
            folderStore.persistOrder(order, current.order) { saved ->
                _uiState.update {
                    if (it is LibraryUiState.Success && it.order == order) {
                        it.copy(order = saved, orderError = true)
                    } else it
                }
            }
        }
    }

    private val resolver = context.contentResolver
    private val readGrant = android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION

    fun selectCover(uri: android.net.Uri) {
        if (savedState.get<android.net.Uri>("coverGrant") == uri) return
        releaseCover()
        try {
            if (resolver.persistedUriPermissions.none { it.uri == uri && it.isReadPermission }) {
                resolver.takePersistableUriPermission(uri, readGrant)
                savedState["coverGrant"] = uri
            }
        } catch (_: SecurityException) {
            // The provider may only grant access until the current task ends.
        }
    }

    private fun releaseCover() {
        val uri = savedState.remove<android.net.Uri>("coverGrant") ?: return
        try {
            resolver.releasePersistableUriPermission(uri, readGrant)
        } catch (_: SecurityException) {
            // Already revoked by the provider.
        }
    }

    override fun onCleared() = releaseCover()

    fun showCreateDialog(show: Boolean) {
        if (!show) releaseCover()
        savedState["createPlaylist"] = show
        _uiState.update { if (it is LibraryUiState.Success) it.copy(isCreateDialogVisible = show, createFailed = false) else it }
    }

    fun createPlaylist(title: String, description: String?, coverUri: String?) {
        val current = _uiState.value as? LibraryUiState.Success ?: return
        val saving = current.beginCreation() ?: return
        if (!_uiState.compareAndSet(current, saving)) return
        viewModelScope.launch {
            val success = try {
                playlistRepository.createPlaylist(title, description, coverUri).isSuccess
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                false
            }
            if (success) {
                showCreateDialog(false)
                loadPlaylists()
            } else {
                _uiState.update {
                    if (it is LibraryUiState.Success) it.copy(creating = false, createFailed = true) else it
                }
            }
        }
    }

    private val errors = kotlinx.coroutines.channels.Channel<Int>(kotlinx.coroutines.channels.Channel.BUFFERED)
    val playbackErrors = errors.receiveAsFlow()
    private var playbackJob: kotlinx.coroutines.Job? = null

    fun playPlaylist(id: String) {
        playbackJob?.cancel()
        playbackJob = viewModelScope.launch {
            try {
                val playlist = playlistRepository.getPlaylistById(id).getOrThrow()
                if (playlist.trackIds.isEmpty()) {
                    errors.send(R.string.playlist_empty_tracks)
                    return@launch
                }
                val catalog = music.scan()
                if (catalog.failed || !catalog.allowed) {
                    errors.send(if (catalog.failed) R.string.scan_failed else R.string.scan_access)
                    return@launch
                }
                val unknown = strings[R.string.device_unknown]
                val items = withContext(Dispatchers.Default) {
                    playlistItems(playlist.trackIds, catalog.tracks, unknown)
                }
                if (items.isEmpty()) errors.send(R.string.playlist_unavailable)
                else player.playPlaylist(items)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                errors.send(R.string.playlist_load_failed)
            }
        }
    }

    fun deletePlaylist(playlistId: String) {
        viewModelScope.launch {
            playlistRepository.deletePlaylist(playlistId)
                .onSuccess { loadPlaylists() }
                .onFailure { _uiState.value = LibraryUiState.Error(strings[R.string.playlist_delete_failed]) }
        }
    }
}


internal fun LibraryUiState.Success.beginCreation(): LibraryUiState.Success? =
    if (creating || !isCreateDialogVisible) null else copy(creating = true, createFailed = false)

internal fun playlistItems(ids: List<String>, tracks: List<Track>, unknown: String): List<TrackUiModel> {
    val catalog = tracks.associateBy { it.id }
    return ids.mapNotNull { id ->
        catalog[id]?.takeUnless { it.audioUrl.isNullOrBlank() }?.let { TrackUiModel(it, it.artistName ?: unknown) }
    }
}
