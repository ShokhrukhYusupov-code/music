package com.shokhrukhyusupov.music.presentation.device

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shokhrukhyusupov.music.data.datasource.local.DeviceMusic
import com.shokhrukhyusupov.music.domain.model.Track
import com.shokhrukhyusupov.music.playback.PlaybackController
import com.shokhrukhyusupov.music.presentation.model.TrackUiModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class DeviceMusicViewModel @Inject constructor(
    val music: DeviceMusic,
    val player: PlaybackController,
) : ViewModel() {
    val history = music.history.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    fun play(track: Track, queue: List<Track>, unknown: String) {
        val items = queue.map { TrackUiModel(it, it.artistName ?: unknown) }
        player.onTrackUiClicked(items.first { it.track.id == track.id }, items)
    }
}
