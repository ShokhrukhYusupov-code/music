package com.shokhrukhyusupov.music.data.datasource.remote

import com.shokhrukhyusupov.music.domain.model.Artist

interface RemoteArtistDataSource {
    suspend fun getArtists(): Result<List<Artist>>
    suspend fun getArtistById(id: String): Result<Artist>
}
