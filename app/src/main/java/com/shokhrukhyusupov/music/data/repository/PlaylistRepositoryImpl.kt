package com.shokhrukhyusupov.music.data.repository

import com.shokhrukhyusupov.music.domain.model.FAVORITES_ID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.emitAll
import com.shokhrukhyusupov.music.data.datasource.local.DeviceMusic
import androidx.core.net.toUri
import com.shokhrukhyusupov.music.data.datasource.local.SqlitePlaylistDataSource
import com.shokhrukhyusupov.music.data.storage.CoverStorageManager
import com.shokhrukhyusupov.music.domain.model.Playlist
import com.shokhrukhyusupov.music.domain.repository.PlaylistRepository
import com.shokhrukhyusupov.music.domain.repository.SecureStorage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject

class PlaylistRepositoryImpl @Inject constructor(
    private val localPlaylistDataSource: SqlitePlaylistDataSource,
    private val coverStorageManager: CoverStorageManager,
    private val device: DeviceMusic,
    private val secureStorage: SecureStorage
) : PlaylistRepository {

    override fun observePlaylist(id: String): Flow<Result<Playlist>> =
        if (id == FAVORITES_ID) device.favorites.map { Result.success(it) }
        else flow { emitAll(localPlaylistDataSource.observePlaylist(id, secureStorage.getUserId())) }

    override suspend fun getLibraryEntries(): Result<List<Playlist>> {
        val userId = secureStorage.getUserId()
        return localPlaylistDataSource.getLibraryEntries(userId)
    }

    override suspend fun getPlaylists(limit: Int, offset: Int): Result<List<Playlist>> {
        val userId = secureStorage.getUserId()

        return localPlaylistDataSource.getPlaylistsForUserPaginated(userId, limit, offset)
    }

    override suspend fun updatePlaylists() =
        localPlaylistDataSource.getPlaylistsForUser(secureStorage.getUserId())

    override suspend fun getPlaylistById(id: String): Result<Playlist> {
        if (id == FAVORITES_ID) return Result.success(device.favorites.first())
        return localPlaylistDataSource.getPlaylistById(id, secureStorage.getUserId())
    }

    override suspend fun createPlaylist(
        title: String,
        description: String?,
        coverUri: String?
    ): Result<Unit> {
        val userId = secureStorage.getUserId()

        val playlistId = UUID.randomUUID().toString()
        val localCoverUri = coverUri?.let { rawUri ->
            val parsed = rawUri.toUri()
            if (parsed.scheme != "content") return Result.failure(IllegalArgumentException("Invalid cover"))
            coverStorageManager.copyFromUri(playlistId, parsed).getOrElse { return Result.failure(it) }
        }

        return localPlaylistDataSource.createPlaylist(
            id = playlistId,
            userId = userId,
            title = title,
            description = description,
            coverUri = localCoverUri,
        ).onFailure { if (localCoverUri != null) coverStorageManager.deleteCover(playlistId) }
    }

    override suspend fun addTracksToPlaylist(playlistId: String, trackIds: Set<String>): Result<Unit> {
        if (playlistId == FAVORITES_ID) return device.setFavorites(trackIds, true)
        return localPlaylistDataSource.addTracksToPlaylist(playlistId, trackIds, secureStorage.getUserId())
    }

    override suspend fun removeTrackFromPlaylist(playlistId: String, trackId: String): Result<Unit> {
        if (playlistId == FAVORITES_ID) return device.setFavorites(setOf(trackId), false)
        return localPlaylistDataSource.removeTrackFromPlaylist(playlistId, trackId, secureStorage.getUserId())
    }

    override suspend fun deletePlaylist(playlistId: String): Result<Unit> =
        localPlaylistDataSource.deletePlaylist(playlistId, secureStorage.getUserId()).onSuccess {
            coverStorageManager.deleteCover(playlistId)
        }
}
