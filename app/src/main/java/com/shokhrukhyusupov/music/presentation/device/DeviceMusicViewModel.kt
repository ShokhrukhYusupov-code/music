package com.shokhrukhyusupov.music.presentation.device

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.shokhrukhyusupov.music.data.datasource.local.DeviceMusic
import com.shokhrukhyusupov.music.domain.model.Track
import com.shokhrukhyusupov.music.playback.PlaybackController
import com.shokhrukhyusupov.music.presentation.model.TrackUiModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.flow
import com.shokhrukhyusupov.music.domain.repository.ArtistRepository
import javax.inject.Inject

@HiltViewModel
class DeviceMusicViewModel @Inject constructor(
    private val music: DeviceMusic,
    val player: PlaybackController,
    artists: ArtistRepository,
) : ViewModel() {
    val permission = music.permission
    fun toggleFavorite(id: String) = music.updateListening(id, favorite = true)
    val historyFailed = music.historyFailed
    val catalog = music.catalog
    fun refresh(force: Boolean = true) = music.refresh(force)
    suspend fun save(options: com.shokhrukhyusupov.music.domain.model.ScanOptions) =
        music.scan(true, options).let { !it.failed && !it.saveFailed }

    suspend fun previewCleanup(): Set<String> {
        val catalog = music.scan(true)
        check(catalog.allowed && !catalog.failed)
        return music.missing()
    }
    suspend fun confirmCleanup(ids: Set<String>): Int {
        val count = music.forget(ids)
        music.scan(true)
        return count
    }

    val history = music.history.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    // MediaStore artist IDs are local to the device and differ from catalog IDs.
    val artistAvatars = flow {
        val urls = artists.getArtists().getOrDefault(emptyList()).mapNotNull { artist ->
            val url = artist.avatarUrl?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            artist.name.trim().lowercase() to url
        }
        emit(urls.toMap())
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyMap())

    private var selection: Job? = null

    fun play(track: Track, queue: List<Track>, unknown: String) {
        selection?.cancel()
        selection = viewModelScope.launch {
            val items = withContext(Dispatchers.Default) {
                queue.map { TrackUiModel(it, it.artistName ?: unknown) }
            }
            player.onTrackUiClicked(TrackUiModel(track, track.artistName ?: unknown), items)
        }
    }
}
