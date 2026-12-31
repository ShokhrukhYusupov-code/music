package com.shokhrukhyusupov.music.presentation.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shokhrukhyusupov.music.data.repository.LibraryFolderStore
import com.shokhrukhyusupov.music.domain.model.LibraryFolder
import com.shokhrukhyusupov.music.domain.model.withFolder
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
    private val playlistRepository: PlaylistRepository,
    private val folderStore: LibraryFolderStore,
) : ViewModel() {
    private val _uiState = MutableStateFlow<LibraryUiState>(LibraryUiState.Loading)
    val uiState = _uiState.asStateFlow()

    init {
        loadPlaylists()
    }

    fun loadPlaylists() {
        viewModelScope.launch {
            _uiState.value = LibraryUiState.Loading
            try {
                val entries = playlistRepository.getLibraryEntries().getOrThrow()
                val ids = entries.mapTo(hashSetOf()) { it.id }
                val folders = folderStore.read().map { it.copy(playlistIds = it.playlistIds.intersect(ids)) }
                _uiState.value = LibraryUiState.Success(entries, folders, folderStore.readOrder())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = LibraryUiState.Error(e.message ?: "Не удалось загрузить медиатеку")
            }
        }
    }

    suspend fun changeFolder(folder: LibraryFolder, delete: Boolean) {
        val folders = folderStore.update { current ->
            if (delete) current.filterNot { it.id == folder.id } else current.withFolder(folder)
        }
        _uiState.update { if (it is LibraryUiState.Success) it.copy(folders = folders) else it }
    }

    fun reorderTabs(order: List<String>) {
        val current = _uiState.value as? LibraryUiState.Success ?: return
        _uiState.value = current.copy(order = order, orderError = false)
        viewModelScope.launch {
            try {
                folderStore.saveOrder(order)
            } catch (e: java.io.IOException) {
                val saved = try {
                    folderStore.readOrder()
                } catch (_: java.io.IOException) {
                    current.order
                }
                _uiState.update {
                    if (it is LibraryUiState.Success && it.order == order) {
                        it.copy(order = saved, orderError = true)
                    } else it
                }
            }
        }
    }

    fun showCreateDialog(show: Boolean) {
        _uiState.update { if (it is LibraryUiState.Success) it.copy(isCreateDialogVisible = show) else it }
    }

    fun createPlaylist(title: String, description: String?, coverUri: String?) {
        viewModelScope.launch {
            playlistRepository.createPlaylist(title, description, coverUri)
                .onSuccess { loadPlaylists() }
                .onFailure { _uiState.value = LibraryUiState.Error(it.message ?: "Ошибка создания плейлиста") }
        }
    }

    fun deletePlaylist(playlistId: String) {
        viewModelScope.launch {
            playlistRepository.deletePlaylist(playlistId)
                .onSuccess { loadPlaylists() }
                .onFailure { _uiState.value = LibraryUiState.Error(it.message ?: "Ошибка удаления плейлиста") }
        }
    }
}
