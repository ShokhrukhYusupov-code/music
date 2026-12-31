package com.shokhrukhyusupov.music.data.datasource.local

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.shokhrukhyusupov.music.data.db.MusicDatabaseHelper
import com.shokhrukhyusupov.music.domain.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SqliteTrackDataSource(
    private val dbHelper: MusicDatabaseHelper,
) : LocalTrackDataSource {

    override suspend fun getTracks(): Result<List<Track>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val db = dbHelper.readableDatabase
                val sql = """
                    SELECT id, title, artist_id, album_id, duration, cover_url, audio_url
                    FROM tracks WHERE id NOT LIKE 'device:%'
                """.trimIndent()

                db.rawQuery(sql, null).use { cursor ->
                    val tracks = mutableListOf<Track>()
                    while (cursor.moveToNext()) {
                        tracks += cursor.toTrack()
                    }
                    tracks
                }
            }
        }

    override suspend fun getTrackById(id: String): Result<Track> =
        withContext(Dispatchers.IO) {
            runCatching {
                val db = dbHelper.readableDatabase
                val sql = """
                    SELECT id, title, artist_id, album_id, duration, cover_url, audio_url
                    FROM tracks
                    WHERE id = ?
                    LIMIT 1
                """.trimIndent()

                db.rawQuery(sql, arrayOf(id)).use { cursor ->
                    if (!cursor.moveToFirst()) {
                        throw NoSuchElementException("Track with id=$id not found")
                    }
                    cursor.toTrack()
                }
            }
        }

    override suspend fun saveTracks(tracks: List<Track>): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val db = dbHelper.writableDatabase
                db.beginTransaction()
                try {
                    for (track in tracks) {
                        ensureParentReferences(db, track)
                        val values = track.toContentValues()
                        val updatedRows = db.update(
                            "tracks",
                            values,
                            "id = ?",
                            arrayOf(track.id),
                        )
                        if (updatedRows == 0) {
                            db.insertWithOnConflict(
                                "tracks",
                                null,
                                values,
                                SQLiteDatabase.CONFLICT_IGNORE,
                            )
                        }
                    }
                    db.setTransactionSuccessful()
                } finally {
                    db.endTransaction()
                }
            }
        }

    private fun ensureParentReferences(db: SQLiteDatabase, track: Track) {
        db.execSQL(
            "INSERT OR IGNORE INTO artists (id, name) VALUES (?, ?)",
            arrayOf(track.artistId, track.artistName ?: track.artistId),
        )
        db.execSQL(
            "INSERT OR IGNORE INTO albums (id, title, artist_id, cover_url) VALUES (?, ?, ?, ?)",
            arrayOf(track.albumId, track.albumName ?: track.albumId, track.artistId, track.coverUrl),
        )
    }

    private fun Cursor.toTrack(): Track {
        val coverUrlIndex = getColumnIndexOrThrow("cover_url")
        val audioUrlIndex = getColumnIndexOrThrow("audio_url")
        return Track(
            id = getString(getColumnIndexOrThrow("id")),
            title = getString(getColumnIndexOrThrow("title")),
            artistId = getString(getColumnIndexOrThrow("artist_id")),
            albumId = getString(getColumnIndexOrThrow("album_id")),
            duration = getLong(getColumnIndexOrThrow("duration")),
            coverUrl = if (isNull(coverUrlIndex)) null else getString(coverUrlIndex),
            audioUrl = if (isNull(audioUrlIndex)) null else getString(audioUrlIndex),
        )
    }

    private fun Track.toContentValues(): ContentValues =
        ContentValues().apply {
            put("id", id)
            put("title", title)
            put("artist_id", artistId)
            put("album_id", albumId)
            put("duration", duration)
            put("cover_url", coverUrl)
            put("audio_url", audioUrl)
        }
}