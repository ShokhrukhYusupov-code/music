package com.shokhrukhyusupov.music.data.datasource.local

import com.shokhrukhyusupov.music.domain.model.Track

interface LocalTrackDataSource {
    suspend fun getTracks(): Result<List<Track>>
    suspend fun getTrackById(id: String): Result<Track>
    suspend fun identities(): Map<String, Long>
    suspend fun forgetMissing(ids: Set<String>, owner: String)
    suspend fun saveTracks(tracks: List<Track>): Result<Unit>
}
