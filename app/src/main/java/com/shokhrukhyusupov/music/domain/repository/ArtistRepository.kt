package com.shokhrukhyusupov.music.domain.repository

import com.shokhrukhyusupov.music.domain.model.Artist

interface ArtistRepository {
    suspend fun getArtists(): Result<List<Artist>>
    suspend fun getArtist(id: String): Result<Artist>
}