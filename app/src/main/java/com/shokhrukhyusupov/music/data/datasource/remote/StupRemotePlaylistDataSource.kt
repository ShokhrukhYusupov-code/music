package com.shokhrukhyusupov.music.data.datasource.remote

import com.shokhrukhyusupov.music.domain.model.Playlist
import com.shokhrukhyusupov.music.domain.repository.SecureStorage
import javax.inject.Inject

class StubRemotePlaylistDataSource @Inject constructor(
    private val secureStorage: SecureStorage
) : RemotePlaylistDataSource {

    private val samplePlaylists = mutableListOf<Playlist>()

    // Поддержка пагинации (limit и offset)
    override suspend fun getPlaylists(limit: Int, offset: Int): Result<List<Playlist>> = runCatching {
        samplePlaylists.drop(offset).take(limit)
    }

    override suspend fun getPlaylistById(id: String): Result<Playlist> = runCatching {
        samplePlaylists.firstOrNull { it.id == id }
            ?: throw NoSuchElementException("Плейлист с id=$id не найден на сервере")
    }

    override suspend fun createPlaylist(title: String, description: String?, coverUrl: String?): Result<Unit> =
        runCatching {
            val currentUserId = secureStorage.getUserId() ?: "default_user_id"
            val newPlaylist = Playlist(
                id = "remote_${System.currentTimeMillis()}",
                userId = currentUserId,
                title = title,
                description = description,
                coverUrl = coverUrl, // Сохраняем обложку
                trackIds = emptyList()
            )
            samplePlaylists.add(newPlaylist)
        }

    override suspend fun addTrackToPlaylist(playlistId: String, trackId: String): Result<Unit> =
        runCatching {
            val playlist = samplePlaylists.firstOrNull { it.id == playlistId }
            if (playlist != null) {
                // Эмулируем добавление трека в памяти стейба
                val updatedTracks = playlist.trackIds.toMutableList().apply {
                    if (!contains(trackId)) add(trackId)
                }
                val index = samplePlaylists.indexOf(playlist)
                samplePlaylists[index] = playlist.copy(trackIds = updatedTracks)
            }
        }

    override suspend fun removeTrackFromPlaylist(playlistId: String, trackId: String): Result<Unit> =
        runCatching {
            val playlist = samplePlaylists.firstOrNull { it.id == playlistId }
            if (playlist != null) {
                val updatedTracks = playlist.trackIds.filter { it != trackId }
                val index = samplePlaylists.indexOf(playlist)
                samplePlaylists[index] = playlist.copy(trackIds = updatedTracks)
            }
        }

    override suspend fun deletePlaylist(playlistId: String): Result<Unit> =
        runCatching {
            samplePlaylists.removeAll { it.id == playlistId }
        }
}