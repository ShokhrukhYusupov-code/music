package com.shokhrukhyusupov.music.data.repository

import android.content.Context
import android.net.Uri
import androidx.annotation.RawRes
import com.shokhrukhyusupov.music.R
import com.shokhrukhyusupov.music.data.datasource.local.LocalTrackDataSource
import com.shokhrukhyusupov.music.data.datasource.remote.RemoteTrackDataSource
import com.shokhrukhyusupov.music.domain.model.Track
import com.shokhrukhyusupov.music.domain.repository.TrackRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class TrackRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val device: com.shokhrukhyusupov.music.data.datasource.local.DeviceMusic,
    private val storage: com.shokhrukhyusupov.music.domain.repository.SecureStorage,
    private val localTrackDataSource: LocalTrackDataSource,
    private val remoteTrackDataSource: RemoteTrackDataSource,
) : TrackRepository {

    override suspend fun getTracks(): Result<List<Track>> {
        val tracks = device.scan().tracks
        if (storage.getUserId() == "guest") return Result.success(tracks)
        return remoteTracks().fold(
            onSuccess = { remote -> Result.success(tracks + remote.filterNot { it.id.startsWith("device:") }) },
            onFailure = { if (tracks.isEmpty()) Result.failure(it) else Result.success(tracks) },
        )
    }

    private suspend fun remoteTracks(): Result<List<Track>> {
        val remoteResult = remoteTrackDataSource.getTracks()

        remoteResult.onSuccess { remoteTracks ->
            val hasMissingAudio = remoteTracks.any { it.audioUrl.isNullOrBlank() }
            val existingAudioById = if (hasMissingAudio) {
                localTrackDataSource.getTracks()
                    .getOrDefault(emptyList())
                    .associate { it.id to it.audioUrl }
                    .filterValues { !it.isNullOrBlank() }
            } else {
                emptyMap()
            }

            val mergedTracks = remoteTracks.map { track ->
                val preservedAudioUrl = track.audioUrl?.takeIf { it.isNotBlank() }
                    ?: existingAudioById[track.id]
                    ?: defaultRawAudioUrlFor(track.id)
                track.copy(audioUrl = preservedAudioUrl)
            }

            // Сохраняем треки в SQLite с сохранённым audioUrl; сбой кэша не должен ломать ответ сети
            localTrackDataSource.saveTracks(mergedTracks)
            return Result.success(mergedTracks)
        }

        val localResult = localTrackDataSource.getTracks()
        return localResult.fold(
            onSuccess = { localTracks ->
                if (localTracks.isNotEmpty()) {
                    Result.success(
                        localTracks.map { track ->
                            if (!track.audioUrl.isNullOrBlank()) {
                                track
                            } else {
                                track.copy(audioUrl = defaultRawAudioUrlFor(track.id))
                            }
                        }
                    )
                } else {
                    remoteResult
                }
            },
            onFailure = {
                remoteResult
            },
        )
    }

    override suspend fun getTrackById(id: String): Result<Track> {
        if (id.startsWith("device:")) {
            return runCatching { device.scan().tracks.first { it.id == id } }
        }
        val localResult = localTrackDataSource.getTrackById(id)
        if (localResult.isSuccess) {
            val localTrack = localResult.getOrThrow()
            val resolvedTrack = if (!localTrack.audioUrl.isNullOrBlank()) {
                localTrack
            } else {
                localTrack.copy(audioUrl = defaultRawAudioUrlFor(localTrack.id))
            }
            return Result.success(resolvedTrack)
        }

        val remoteResult = remoteTrackDataSource.getTrackById(id)
        return remoteResult.map { remoteTrack ->
            val fallbackAudioUrl = remoteTrack.audioUrl?.takeIf { it.isNotBlank() }
                ?: defaultRawAudioUrlFor(remoteTrack.id)
            remoteTrack.copy(audioUrl = fallbackAudioUrl)
        }
    }

    private fun defaultRawAudioUrlFor(trackId: String): String = when (trackId) {
        "1" -> rawUri(R.raw.track_1)
        "2" -> rawUri(R.raw.track_2)
        "3" -> rawUri(R.raw.track_3)
        "4" -> rawUri(R.raw.track_4)
        else -> rawUri(R.raw.track_1)
    }

    private fun rawUri(@RawRes resId: Int): String =
        Uri.Builder()
            .scheme("android.resource")
            .authority(context.packageName)
            .appendPath(resId.toString())
            .build()
            .toString()
}