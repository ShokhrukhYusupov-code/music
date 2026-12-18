package com.shokhrukhyusupov.music.presentation.model

import com.shokhrukhyusupov.music.domain.model.Track

data class TrackUiModel(
    val track: Track,
    val artistName: String,
)
