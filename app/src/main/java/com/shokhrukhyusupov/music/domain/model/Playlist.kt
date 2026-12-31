package com.shokhrukhyusupov.music.domain.model

data class Playlist(
    val id: String,
    val userId: String,
    val title: String,
    val description: String? = null,
    val coverUri: String? = null,
    val trackIds: List<String> = emptyList(),
)

internal const val FAVORITES_ID = "builtin:favorites"
