package com.shokhrukhyusupov.music.data.repository

import com.shokhrukhyusupov.music.data.datasource.local.DeviceMusic
import com.shokhrukhyusupov.music.domain.model.Track
import com.shokhrukhyusupov.music.domain.repository.TrackRepository
import javax.inject.Inject

class TrackRepositoryImpl @Inject constructor(private val device: DeviceMusic) : TrackRepository {
    override suspend fun getTracks(): Result<List<Track>> {
        val catalog = device.scan()
        if (catalog.failed) return Result.failure(java.io.IOException("MediaStore"))
        return Result.success(catalog.tracks)
    }

    override suspend fun getTrackById(id: String): Result<Track> =
        getTracks().mapCatching { tracks -> tracks.first { it.id == id } }
}
