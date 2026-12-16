package com.shokhrukhyusupov.music.data.datasource.remote

import com.shokhrukhyusupov.music.domain.model.Artist
import javax.inject.Inject

class StubRemoteArtistDataSource @Inject constructor() : RemoteArtistDataSource {

    private val stubArtists = listOf(
        Artist(id = "artist_1", name = "MACAN", avatarUrl = null),
        Artist(id = "artist_2", name = "Miyagi & Andy Panda", avatarUrl = null),
        Artist(id = "artist_3", name = "The Weeknd", avatarUrl = null),
        Artist(id = "artist_4", name = "Скриптонит", avatarUrl = null),
    )

    override suspend fun getArtists(): Result<List<Artist>> = runCatching {
        stubArtists.toList()
    }

    override suspend fun getArtistById(id: String): Result<Artist> = runCatching {
        stubArtists.firstOrNull { it.id == id }
            ?: throw NoSuchElementException("Артист с id=$id не найден на сервере")
    }
}
