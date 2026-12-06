package com.shokhrukhyusupov.music.data.repository

import android.content.Context
import androidx.annotation.OptIn
import androidx.annotation.RawRes
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.RawResourceDataSource
//import com.shokhrukhyusupov.music.data.datasource.local.LocalTrackDataSource
//import com.shokhrukhyusupov.music.data.datasource.remote.RemoteTrackDataSource
import com.shokhrukhyusupov.music.R
import com.shokhrukhyusupov.music.domain.model.Track
import com.shokhrukhyusupov.music.domain.repository.TrackRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class TrackRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
//    private val localTrackDataSource: LocalTrackDataSource,
//    private val remoteTrackDataSource: RemoteTrackDataSource,
) : TrackRepository {

    private val sampleTracks: List<Track> by lazy {
        listOf(
            Track(
                id = "1",
                title = "Midnight Drive",
                artistId = "artist_1",
                albumId = "album_1",
                duration = 214_000L,
                coverUrl = null,
                audioUrl = rawUri(R.raw.track_1),
            ),
            Track(
                id = "2",
                title = "Neon Horizon",
                artistId = "artist_1",
                albumId = "album_1",
                duration = 189_500L,
                coverUrl = null,
                audioUrl = rawUri(R.raw.track_2),
            ),
            Track(
                id = "3",
                title = "Echoes in Rain",
                artistId = "artist_2",
                albumId = "album_2",
                duration = 246_000L,
                coverUrl = null,
                audioUrl = rawUri(R.raw.track_3),
            ),
            Track(
                id = "4",
                title = "Morning Pulse",
                artistId = "artist_3",
                albumId = "album_3",
                duration = 162_300L,
                coverUrl = null,
                audioUrl = rawUri(R.raw.track_4),
            ),
            Track(
                id = "5",
                title = "Error test",
                artistId = "error_test",
                albumId = "album_test",
                duration = 214_000L,
                coverUrl = null,
                audioUrl = "android.resource://${context.packageName}/raw/non_existent_track",
            ),
        )
    }

    override suspend fun getTracks(): Result<List<Track>> =
        Result.success(sampleTracks)

    override suspend fun getTrackById(id: String): Result<Track> {
        val track = sampleTracks.find { it.id == id }
        return if (track != null) {
            Result.success(track)
        } else {
            Result.failure(NoSuchElementException("Track with id=$id not found"))
        }
    }

    @OptIn(UnstableApi::class)
    private fun rawUri(@RawRes resId: Int): String =
        RawResourceDataSource.buildRawResourceUri(resId).toString()

//    override suspend fun getTracks(): Result<List<Track>> {
//        val remoteResult = remoteTrackDataSource.getTracks()
//
//        remoteResult.onSuccess { remoteTracks ->
//            // Кэшируем свежие данные в SQLite; сбой записи в кэш не должен ломать успешный ответ сети
//            localTrackDataSource.saveTracks(remoteTracks)
//            return Result.success(remoteTracks)
//        }
//
//        // Если сеть упала — пробуем отдать локальные данные из SQLite
//        val localResult = localTrackDataSource.getTracks()
//        return localResult.fold(
//            onSuccess = { localTracks ->
//                if (localTracks.isNotEmpty()) {
//                    Result.success(localTracks)
//                } else {
//                    // В кэше пусто — возвращаем исходную ошибку сети, чтобы UI понял причину
//                    remoteResult
//                }
//            },
//            onFailure = {
//                // И сеть, и локальная БД завершились ошибкой
//                remoteResult
//            },
//        )
//    }
//
//    override suspend fun getTrackById(id: String): Result<Track> {
//        val localResult = localTrackDataSource.getTrackById(id)
//        if (localResult.isSuccess) {
//            return localResult
//        }
//
//        return remoteTrackDataSource.getTrackById(id)
//    }
}