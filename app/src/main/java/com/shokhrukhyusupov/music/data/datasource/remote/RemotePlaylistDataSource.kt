package com.shokhrukhyusupov.music.data.datasource.remote

import com.shokhrukhyusupov.music.domain.model.Playlist

interface RemotePlaylistDataSource {
    suspend fun getPlaylists(limit: Int = 20, offset: Int = 0): Result<List<Playlist>>
    suspend fun getPlaylistById(id: String): Result<Playlist>
    suspend fun createPlaylist(
        id: String,
        title: String,
        description: String?,
        coverUri: String?,
    ): Result<Unit>
    suspend fun addTrackToPlaylist(playlistId: String, trackId: String): Result<Unit>
    suspend fun removeTrackFromPlaylist(playlistId: String, trackId: String): Result<Unit>
    suspend fun deletePlaylist(playlistId: String): Result<Unit>
}