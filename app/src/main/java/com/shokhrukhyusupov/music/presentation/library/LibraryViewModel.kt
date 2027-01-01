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
import javax.inject.Inject

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val strings: com.shokhrukhyusupov.music.core.locale.LocalStrings,
    private val playlistRepository: PlaylistRepository,
    private val folderStore: LibraryFolderStore,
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

    fun showCreateDialog(show: Boolean) {
        savedState["createPlaylist"] = show
        _uiState.update { if (it is LibraryUiState.Success) it.copy(isCreateDialogVisible = show) else it }
    }

    fun createPlaylist(title: String, description: String?, coverUri: String?) {
        viewModelScope.launch {
            playlistRepository.createPlaylist(title, description, coverUri)
                .onSuccess {
                    showCreateDialog(false)
                    loadPlaylists()
                }
                .onFailure { _uiState.value = LibraryUiState.Error(strings[R.string.playlist_create_failed]) }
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
