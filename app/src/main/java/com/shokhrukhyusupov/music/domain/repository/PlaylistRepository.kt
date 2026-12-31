package com.shokhrukhyusupov.music.domain.repository

import com.shokhrukhyusupov.music.domain.model.Playlist
import kotlinx.coroutines.flow.Flow

interface PlaylistRepository {
    suspend fun getLibraryEntries(): Result<List<Playlist>>
    fun observePlaylist(id: String): Flow<Result<Playlist>>
    suspend fun getPlaylists(limit: Int = 20, offset: Int = 0): Result<List<Playlist>>
    suspend fun updatePlaylists(): Result<List<Playlist>>
    suspend fun getPlaylistById(id: String): Result<Playlist>
    suspend fun createPlaylist(title: String, description: String?, coverUri: String?): Result<Unit>
    suspend fun addTracksToPlaylist(playlistId: String, trackIds: Set<String>): Result<Unit>
    suspend fun removeTrackFromPlaylist(playlistId: String, trackId: String): Result<Unit>
    suspend fun deletePlaylist(playlistId: String): Result<Unit>
}