package com.shokhrukhyusupov.music.data.repository

import com.shokhrukhyusupov.music.domain.model.FAVORITES_ID
import kotlinx.coroutines.flow.first
import com.shokhrukhyusupov.music.data.datasource.local.DeviceMusic
import androidx.core.net.toUri
import com.shokhrukhyusupov.music.data.datasource.local.SqlitePlaylistDataSource
import com.shokhrukhyusupov.music.data.datasource.remote.RemotePlaylistDataSource
import com.shokhrukhyusupov.music.data.storage.CoverStorageManager
import com.shokhrukhyusupov.music.domain.model.Playlist
import com.shokhrukhyusupov.music.domain.repository.PlaylistRepository
import com.shokhrukhyusupov.music.domain.repository.SecureStorage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onSubscription
import java.util.UUID
import javax.inject.Inject

class PlaylistRepositoryImpl @Inject constructor(
    private val remotePlaylistDataSource: RemotePlaylistDataSource,
    private val localPlaylistDataSource: SqlitePlaylistDataSource,
    private val coverStorageManager: CoverStorageManager,
    private val device: DeviceMusic,
    private val secureStorage: SecureStorage
) : PlaylistRepository {

    private val trackChanges = MutableSharedFlow<String>()

    override fun observePlaylist(id: String): Flow<Result<Playlist>> =
        if (id == FAVORITES_ID) device.favorites.map { Result.success(it) }
        else trackChanges.onSubscription { emit(id) }
            .filter { it == id }
            .conflate()
            .map { getPlaylistById(id) }

    override suspend fun getLibraryEntries(): Result<List<Playlist>> {
        val userId = secureStorage.getUserId()
            ?: return Result.failure(IllegalStateException("Пользователь не авторизован"))
        return localPlaylistDataSource.getLibraryEntries(userId)
    }

    override suspend fun getPlaylists(limit: Int, offset: Int): Result<List<Playlist>> {
        val userId = secureStorage.getUserId()
            ?: return Result.failure(IllegalStateException("Пользователь не авторизован"))

        return localPlaylistDataSource.getPlaylistsForUserPaginated(userId, limit, offset)
    }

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
        if (id == FAVORITES_ID) return Result.success(device.favorites.first())
        return localPlaylistDataSource.getPlaylistById(id)
            .recoverCatching {
                remotePlaylistDataSource.getPlaylistById(id).getOrThrow()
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

        return localPlaylistDataSource.createPlaylist(
            id = playlistId,
            userId = userId,
            title = title,
            description = description,
            coverUri = localCoverUri,
        ).onSuccess {
            if (userId != "guest") remotePlaylistDataSource.createPlaylist(
                id = playlistId,
                title = title,
                description = description,
                coverUri = localCoverUri,
            )
        }
    }

    override suspend fun addTracksToPlaylist(playlistId: String, trackIds: Set<String>): Result<Unit> {
        if (playlistId == FAVORITES_ID) return device.setFavorites(trackIds, true)
        return localPlaylistDataSource.addTracksToPlaylist(playlistId, trackIds)
            .onSuccess {
                trackChanges.emit(playlistId)
                for (trackId in trackIds) {
                    if (!trackId.startsWith("device:")) remotePlaylistDataSource.addTrackToPlaylist(playlistId, trackId)
                }
            }
    }

    override suspend fun removeTrackFromPlaylist(
        playlistId: String,
        trackId: String
    ): Result<Unit> {
        if (playlistId == FAVORITES_ID) return device.setFavorites(setOf(trackId), false)
        return localPlaylistDataSource.removeTrackFromPlaylist(playlistId, trackId)
            .onSuccess {
                trackChanges.emit(playlistId)
                if (!trackId.startsWith("device:")) remotePlaylistDataSource.removeTrackFromPlaylist(playlistId, trackId)
            }
    }

    override suspend fun deletePlaylist(playlistId: String): Result<Unit> {
        return localPlaylistDataSource.deletePlaylist(playlistId)
            .onSuccess {
                coverStorageManager.deleteCover(playlistId)
                if (secureStorage.getUserId() != "guest") remotePlaylistDataSource.deletePlaylist(playlistId)
            }
    }
}