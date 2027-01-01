package com.shokhrukhyusupov.music.data.datasource.remote

import android.content.Context
import android.net.Uri
import androidx.annotation.RawRes
import com.shokhrukhyusupov.music.R
import com.shokhrukhyusupov.music.domain.model.Track
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class StubRemoteTrackDataSource @Inject constructor(
    @ApplicationContext private val context: Context,
) : RemoteTrackDataSource {

    override suspend fun getTracks(): Result<List<Track>> = runCatching {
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
                artistId = "artist_2",
                albumId = "album_2",
                duration = 186_000L,
                coverUrl = null,
                audioUrl = rawUri(R.raw.track_2),
            ),
            Track(
                id = "3",
                title = "Velvet Echoes",
                artistId = "artist_3",
                albumId = "album_3",
                duration = 242_000L,
                coverUrl = null,
                audioUrl = rawUri(R.raw.track_3),
            ),
            Track(
                id = "4",
                title = "Solar Drift",
                artistId = "artist_4",
                albumId = "album_4",
                duration = 198_000L,
                coverUrl = null,
                audioUrl = rawUri(R.raw.track_4),
            ),
            Track(
                id = "5",
                title = "Exception Test",
                artistId = "exception",
                albumId = "exception",
                duration = 214_000L,
                coverUrl = null,
                audioUrl = "android.resource://${context.packageName}/raw/non_existent_track",
            ),
            Track(
                id = "6",
                title = "Exception Test",
                artistId = "exception",
                albumId = "exception",
                duration = 214_000L,
                coverUrl = null,
                audioUrl = "android.resource://${context.packageName}/raw/non_existent_track",
            ),
            Track(
                id = "7",
                title = "Exception Test",
                artistId = "exception",
                albumId = "exception",
                duration = 214_000L,
                coverUrl = null,
                audioUrl = "android.resource://${context.packageName}/raw/non_existent_track",
            ),
            Track(
                id = "8",
                title = "Exception Test",
                artistId = "exception",
                albumId = "exception",
                duration = 214_000L,
                coverUrl = null,
                audioUrl = "android.resource://${context.packageName}/raw/non_existent_track",
            ),
            Track(
                id = "9",
                title = "Exception Test",
                artistId = "exception",
                albumId = "exception",
                duration = 214_000L,
                coverUrl = null,
                audioUrl = "android.resource://${context.packageName}/raw/non_existent_track",
            ),
            Track(
                id = "10",
                title = "Exception Test",
                artistId = "exception",
                albumId = "exception",
                duration = 214_000L,
                coverUrl = null,
                audioUrl = "android.resource://${context.packageName}/raw/non_existent_track",
            ),
            Track(
                id = "11",
                title = "Exception Test",
                artistId = "exception",
                albumId = "exception",
                duration = 214_000L,
                coverUrl = null,
                audioUrl = "android.resource://${context.packageName}/raw/non_existent_track",
            ),
            Track(
                id = "12",
                title = "Exception Test",
                artistId = "exception",
                albumId = "exception",
                duration = 214_000L,
                coverUrl = null,
                audioUrl = "android.resource://${context.packageName}/raw/non_existent_track",
            ),
            Track(
                id = "13",
                title = "Exception Test",
                artistId = "exception",
                albumId = "exception",
                duration = 214_000L,
                coverUrl = null,
                audioUrl = "android.resource://${context.packageName}/raw/non_existent_track",
            ),
            Track(
                id = "14",
                title = "Exception Test",
                artistId = "exception",
                albumId = "exception",
                duration = 214_000L,
                coverUrl = null,
                audioUrl = "android.resource://${context.packageName}/raw/non_existent_track",
            ),
            Track(
                id = "15",
                title = "Exception Test",
                artistId = "exception",
                albumId = "exception",
                duration = 214_000L,
                coverUrl = null,
                audioUrl = "android.resource://${context.packageName}/raw/non_existent_track",
            ),
            Track(
                id = "16",
                title = "Exception Test",
                artistId = "exception",
                albumId = "exception",
                duration = 214_000L,
                coverUrl = null,
                audioUrl = "android.resource://${context.packageName}/raw/non_existent_track",
            ),
        )
    }

    override suspend fun getTrackById(id: String): Result<Track> =
        getTracks().mapCatching { tracks ->
            tracks.firstOrNull { it.id == id }
                ?: throw NoSuchElementException("Track with id=$id not found")
        }

    private fun rawUri(@RawRes resId: Int): String =
        Uri.Builder()
            .scheme("android.resource")
            .authority(context.packageName)
            .appendPath(resId.toString())
            .build()
            .toString()
}