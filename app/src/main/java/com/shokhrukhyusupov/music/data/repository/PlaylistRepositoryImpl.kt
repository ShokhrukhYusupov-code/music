package com.shokhrukhyusupov.music.data.repository

import androidx.core.net.toUri
import com.shokhrukhyusupov.music.data.datasource.local.SqlitePlaylistDataSource
import com.shokhrukhyusupov.music.data.datasource.remote.RemotePlaylistDataSource
import com.shokhrukhyusupov.music.data.storage.CoverStorageManager
import com.shokhrukhyusupov.music.domain.model.Playlist
import com.shokhrukhyusupov.music.domain.repository.PlaylistRepository
import com.shokhrukhyusupov.music.domain.repository.SecureStorage
import java.util.UUID
import javax.inject.Inject

class PlaylistRepositoryImpl @Inject constructor(
    private val remotePlaylistDataSource: RemotePlaylistDataSource,
    private val localPlaylistDataSource: SqlitePlaylistDataSource,
    private val coverStorageManager: CoverStorageManager,
    private val secureStorage: SecureStorage
) : PlaylistRepository {

    // Local-First: мгновенное чтение из локального кэша с пагинацией
    override suspend fun getPlaylists(limit: Int, offset: Int): Result<List<Playlist>> {
        val userId = secureStorage.getUserId()
            ?: return Result.failure(IllegalStateException("Пользователь не авторизован"))

        return localPlaylistDataSource.getPlaylistsForUserPaginated(userId, limit, offset)
    }

    // Синхронизация с сервером: докачиваем/проверяем локальные обложки и обновляем SQLite
    override suspend fun updatePlaylists(): Result<List<Playlist>> {
        val userId = secureStorage.getUserId()
            ?: return Result.failure(IllegalStateException("Пользователь не авторизован"))

        return remotePlaylistDataSource.getPlaylists(limit = Int.MAX_VALUE, offset = 0)
            .map { remotePlaylists ->
                remotePlaylists.map { playlist ->
                    val syncedCoverUri = coverStorageManager.syncFromRemoteIfNeeded(
                        playlistId = playlist.id,
                        remoteOrLocalUri = playlist.coverUri,
                    )
                    playlist.copy(coverUri = syncedCoverUri)
                }
            }
            .onSuccess { syncedPlaylists ->
                localPlaylistDataSource.savePlaylists(syncedPlaylists)
            }
            .map {
                localPlaylistDataSource.getPlaylistsForUser(userId).getOrThrow()
            }
    }

    override suspend fun getPlaylistById(id: String): Result<Playlist> {
        return remotePlaylistDataSource.getPlaylistById(id)
            .recoverCatching {
                localPlaylistDataSource.getPlaylistById(id).getOrThrow()
            }
    }

    override suspend fun createPlaylist(
        title: String,
        description: String?,
        coverUri: String?
    ): Result<Unit> {
        val userId = secureStorage.getUserId()
            ?: return Result.failure(IllegalStateException("Пользователь не авторизован"))

        val playlistId = UUID.randomUUID().toString()
        val localCoverUri = coverUri?.let { rawUri ->
            val parsed = rawUri.toUri()
            if (parsed.scheme == "content") {
                coverStorageManager.copyFromUri(playlistId, parsed).getOrNull()
            } else {
                rawUri
            }
        }

        return remotePlaylistDataSource.createPlaylist(
            id = playlistId,
            title = title,
            description = description,
            coverUri = localCoverUri,
        ).onSuccess {
            localPlaylistDataSource.createPlaylist(
                id = playlistId,
                userId = userId,
                title = title,
                description = description,
                coverUri = localCoverUri,
            )
        }
    }

    override suspend fun addTrackToPlaylist(playlistId: String, trackId: String): Result<Unit> {
        return remotePlaylistDataSource.addTrackToPlaylist(playlistId, trackId)
            .onSuccess {
                localPlaylistDataSource.addTrackToPlaylist(playlistId, trackId)
            }
    }

    override suspend fun removeTrackFromPlaylist(
        playlistId: String,
        trackId: String
    ): Result<Unit> {
        return remotePlaylistDataSource.removeTrackFromPlaylist(playlistId, trackId)
            .onSuccess {
                localPlaylistDataSource.removeTrackFromPlaylist(playlistId, trackId)
            }
    }

    override suspend fun deletePlaylist(playlistId: String): Result<Unit> {
        return remotePlaylistDataSource.deletePlaylist(playlistId)
            .onSuccess {
                localPlaylistDataSource.deletePlaylist(playlistId)
                coverStorageManager.deleteCover(playlistId)
            }
    }
}