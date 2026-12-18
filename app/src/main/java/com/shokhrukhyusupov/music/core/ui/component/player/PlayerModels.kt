package com.shokhrukhyusupov.music.core.ui.component.player

import com.shokhrukhyusupov.music.presentation.model.TrackUiModel

enum class RepeatModeUi {
    OFF,
    ALL,
    ONE,
}

data class PlayerUiState(
    val currentTrack: TrackUiModel? = null,
    val isPlaying: Boolean = false,
    val progressMs: Long = 0L,
    val durationMs: Long = 0L,
    val isBuffering: Boolean = false,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeUi = RepeatModeUi.OFF,
)
