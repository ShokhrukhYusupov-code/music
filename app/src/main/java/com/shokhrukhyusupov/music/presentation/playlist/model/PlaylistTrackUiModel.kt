package com.shokhrukhyusupov.music.presentation.playlist.model

import com.shokhrukhyusupov.music.domain.model.Track

data class PlaylistTrackUiModel(
    val track: Track,
    val artistName: String,
)
