package com.shokhrukhyusupov.music.data.repository

import com.shokhrukhyusupov.music.data.datasource.local.SqlitePlaylistDataSource
import com.shokhrukhyusupov.music.data.datasource.remote.RemotePlaylistDataSource
import com.shokhrukhyusupov.music.domain.model.Playlist
import com.shokhrukhyusupov.music.domain.repository.PlaylistRepository
import com.shokhrukhyusupov.music.domain.repository.SecureStorage
import javax.inject.Inject

class PlaylistRepositoryImpl @Inject constructor(
    private val remotePlaylistDataSource: RemotePlaylistDataSource,
    private val localPlaylistDataSource: SqlitePlaylistDataSource,
    private val secureStorage: SecureStorage
) : PlaylistRepository {

    // Local-First: мгновенное чтение из локального кэша с пагинацией
    override suspend fun getPlaylists(limit: Int, offset: Int): Result<List<Playlist>> {
        val userId = secureStorage.getUserId()
            ?: return Result.failure(IllegalStateException("Пользователь не авторизован"))

        return localPlaylistDataSource.getPlaylistsForUserPaginated(userId, limit, offset)
    }

    // Принудительное обновление (например, для Pull-to-Refresh)
    override suspend fun updatePlaylists(): Result<List<Playlist>> {
        val userId = secureStorage.getUserId()
            ?: return Result.failure(IllegalStateException("Пользователь не авторизован"))

        return remotePlaylistDataSource.getPlaylists()
            .onSuccess { remotePlaylists ->
                // Аккуратно дополняем локальную базу новыми данными с сервера
                localPlaylistDataSource.savePlaylists(remotePlaylists)
            }
            .map {
                // Возвращаем актуальный локальный список
                localPlaylistDataSource.getPlaylistsForUser(userId).getOrThrow()
            }
    }

    override suspend fun getPlaylistById(id: String): Result<Playlist> {
        return remotePlaylistDataSource.getPlaylistById(id)
            .recoverCatching {
                localPlaylistDataSource.getPlaylistById(id).getOrThrow()
            }
    }

    override suspend fun createPlaylist(title: String, description: String?, coverUrl: String?): Result<Unit> {
        val userId = secureStorage.getUserId()
            ?: return Result.failure(IllegalStateException("Пользователь не авторизован"))

        return remotePlaylistDataSource.createPlaylist(title, description, coverUrl)
            .onSuccess {
                localPlaylistDataSource.createPlaylist(
                    userId = userId,
                    title = title,
                    description = description,
                    coverUrl = coverUrl
                )
            }
    }

    override suspend fun addTrackToPlaylist(playlistId: String, trackId: String): Result<Unit> {
        return remotePlaylistDataSource.addTrackToPlaylist(playlistId, trackId)
            .onSuccess {
                localPlaylistDataSource.addTrackToPlaylist(playlistId, trackId)
            }
    }

    override suspend fun removeTrackFromPlaylist(playlistId: String, trackId: String): Result<Unit> {
        return remotePlaylistDataSource.removeTrackFromPlaylist(playlistId, trackId)
            .onSuccess {
                localPlaylistDataSource.removeTrackFromPlaylist(playlistId, trackId)
            }
    }

    override suspend fun deletePlaylist(playlistId: String): Result<Unit> {
        return remotePlaylistDataSource.deletePlaylist(playlistId)
            .onSuccess {
                localPlaylistDataSource.deletePlaylist(playlistId)
            }
    }
}