package com.shokhrukhyusupov.music.playback

data class PlaybackUiState(
    val currentTrackId: String? = null,
    val isPlaying: Boolean = false,
    val isConnected: Boolean = false,
    val errorMessage: String? = null,
)