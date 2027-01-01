package com.shokhrukhyusupov.music.data.repository

import com.shokhrukhyusupov.music.data.datasource.local.LocalArtistDataSource
import com.shokhrukhyusupov.music.domain.repository.ArtistRepository
import javax.inject.Inject

class ArtistRepositoryImpl @Inject constructor(
    private val localArtistDataSource: LocalArtistDataSource,
) : ArtistRepository {
    override suspend fun getArtists() = localArtistDataSource.getArtists()
    override suspend fun getArtist(id: String) = localArtistDataSource.getArtistById(id)
}
