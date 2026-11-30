package com.shokhrukhyusupov.music.domain.repository

import com.shokhrukhyusupov.music.domain.model.Track

interface TrackRepository {
    suspend fun getTracks(): Result<List<Track>>
    suspend fun getTrackById(id: String): Result<Track>
}