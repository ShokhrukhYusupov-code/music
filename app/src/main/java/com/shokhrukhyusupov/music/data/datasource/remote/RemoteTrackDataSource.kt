package com.shokhrukhyusupov.music.data.datasource.remote

import com.shokhrukhyusupov.music.domain.model.Track

interface RemoteTrackDataSource {
    suspend fun getTracks(): Result<List<Track>>
    suspend fun getTrackById(id: String): Result<Track>
}