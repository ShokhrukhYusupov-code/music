package com.shokhrukhyusupov.music.domain.model

data class Track(
    val id: String,
    val title: String,
    val artistId: String,
    val albumId: String,
    val duration: Long,
    val coverUrl: String?,
    val audioUrl: String? = null,
)