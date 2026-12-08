package com.shokhrukhyusupov.music.presentation.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shokhrukhyusupov.music.domain.repository.PlaylistRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val playlistRepository: PlaylistRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<LibraryUiState>(LibraryUiState.Loading)
    val uiState: StateFlow<LibraryUiState> = _uiState.asStateFlow()

    private var currentOffset = 0
    private val pageSize = 20
    private var isPaging = false

    init {
        loadPlaylists()
    }

    fun loadPlaylists() {
        viewModelScope.launch {
            isPaging = false
            _uiState.value = LibraryUiState.Loading
            currentOffset = 0

            playlistRepository.getPlaylists(limit = pageSize, offset = currentOffset)
                .onSuccess { playlists ->
                    currentOffset += playlists.size
                    _uiState.value = LibraryUiState.Success(
                        playlists = playlists,
                        endReached = playlists.size < pageSize
                    )
                }
                .onFailure { error ->
                    _uiState.value = LibraryUiState.Error(error.message ?: "Не удалось загрузить плейлисты")
                }
        }
    }

    // Подгрузка следующей страницы при прокрутке (Infinite Scroll)
    fun loadMorePlaylists() {
        val currentState = _uiState.value as? LibraryUiState.Success ?: return
        if (isPaging || currentState.isLoadingMore || currentState.endReached) return

        isPaging = true
        viewModelScope.launch {
            _uiState.value = currentState.copy(isLoadingMore = true)

            playlistRepository.getPlaylists(limit = pageSize, offset = currentOffset)
                .onSuccess { newPlaylists ->
                    currentOffset += newPlaylists.size
                    val updatedList = currentState.playlists + newPlaylists
                    _uiState.value = currentState.copy(
                        playlists = updatedList,
                        isLoadingMore = false,
                        endReached = newPlaylists.size < pageSize
                    )
                }
                .onFailure {
                    _uiState.value = currentState.copy(isLoadingMore = false)
                }
            isPaging = false
        }
    }

    fun showCreateDialog(show: Boolean) {
        _uiState.update { currentState ->
            if (currentState is LibraryUiState.Success) {
                currentState.copy(isCreateDialogVisible = show)
            } else {
                currentState
            }
        }
    }

    fun createPlaylist(title: String, description: String?, coverUri: String?) {
        viewModelScope.launch {
            playlistRepository.createPlaylist(title = title, description = description, coverUri = coverUri)
                .onSuccess {
                    showCreateDialog(false)
                    loadPlaylists()
                }
                .onFailure { error ->
                    // Обработка ошибки создания
                }
        }
    }

    fun deletePlaylist(playlistId: String) {
        viewModelScope.launch {
            playlistRepository.deletePlaylist(playlistId)
                .onSuccess {
                    loadPlaylists()
                }
                .onFailure { error ->
                    // Обработка ошибки удаления
                }
        }
    }

    fun syncPlaylists() {
        viewModelScope.launch {
            isPaging = false
            _uiState.value = LibraryUiState.Loading
            currentOffset = 0
            playlistRepository.updatePlaylists()
                .onSuccess { playlists ->
                    currentOffset = playlists.size
                    _uiState.value = LibraryUiState.Success(
                        playlists = playlists,
                        endReached = playlists.size < pageSize,
                    )
                }
                .onFailure { error ->
                    _uiState.value = LibraryUiState.Error(
                        error.message ?: "Ошибка синхронизации",
                    )
                }
        }
    }
}