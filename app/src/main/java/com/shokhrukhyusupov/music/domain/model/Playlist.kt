package com.shokhrukhyusupov.music.domain.model

data class Playlist(
    val id: String,
    val title: String,
    val userId: String,
    val coverUrl: String?,
    val trackIds: List<String>,
)