package com.shokhrukhyusupov.music.domain.repository

import com.shokhrukhyusupov.music.domain.model.Album

interface AlbumRepository {
    suspend fun getAlbums(): Result<List<Album>>
    suspend fun getAlbum(id: String): Result<Album>
}