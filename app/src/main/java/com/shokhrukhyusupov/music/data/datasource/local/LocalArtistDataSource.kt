package com.shokhrukhyusupov.music.data.datasource.local

import com.shokhrukhyusupov.music.domain.model.Artist

interface LocalArtistDataSource {
    suspend fun getArtists(): Result<List<Artist>>
    suspend fun getArtistById(id: String): Result<Artist>
    suspend fun saveArtists(artists: List<Artist>): Result<Unit>
}
