package com.shokhrukhyusupov.music.domain.repository

import com.shokhrukhyusupov.music.domain.model.Playlist

interface PlaylistRepository {
    suspend fun getPlaylists(): Result<List<Playlist>>
    suspend fun getPlaylist(id: String): Result<Playlist>
    suspend fun createPlaylist(name: String): Result<Playlist>
}