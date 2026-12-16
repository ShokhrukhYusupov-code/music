package com.shokhrukhyusupov.music.data.repository

import com.shokhrukhyusupov.music.data.datasource.local.LocalArtistDataSource
import com.shokhrukhyusupov.music.data.datasource.remote.RemoteArtistDataSource
import com.shokhrukhyusupov.music.domain.model.Artist
import com.shokhrukhyusupov.music.domain.repository.ArtistRepository
import javax.inject.Inject

class ArtistRepositoryImpl @Inject constructor(
    private val localArtistDataSource: LocalArtistDataSource,
    private val remoteArtistDataSource: RemoteArtistDataSource,
) : ArtistRepository {

    override suspend fun getArtists(): Result<List<Artist>> {
        val remoteResult = remoteArtistDataSource.getArtists()

        remoteResult.onSuccess { remoteArtists ->
            if (remoteArtists.isNotEmpty()) {
                localArtistDataSource.saveArtists(remoteArtists)
                return Result.success(remoteArtists)
            }
        }

        val localResult = localArtistDataSource.getArtists()
        return localResult.fold(
            onSuccess = { localArtists ->
                if (localArtists.isNotEmpty()) {
                    Result.success(localArtists)
                } else if (remoteResult.isSuccess) {
                    Result.success(emptyList())
                } else {
                    remoteResult
                }
            },
            onFailure = {
                if (remoteResult.isSuccess) remoteResult else localResult
            },
        )
    }

    override suspend fun getArtist(id: String): Result<Artist> {
        val localResult = localArtistDataSource.getArtistById(id)
        if (localResult.isSuccess) {
            return localResult
        }

        val remoteResult = remoteArtistDataSource.getArtistById(id)
        remoteResult.onSuccess { artist ->
            localArtistDataSource.saveArtists(listOf(artist))
        }
        return remoteResult
    }
}
