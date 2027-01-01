package com.shokhrukhyusupov.music.data.datasource.local

import android.content.ContentValues
import androidx.core.database.sqlite.transaction
import com.shokhrukhyusupov.music.domain.model.TrackSource
import com.shokhrukhyusupov.music.domain.model.AudioKind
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
                    SELECT *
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
                    SELECT *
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

    override suspend fun identities() = withContext(Dispatchers.IO) {
        dbHelper.readableDatabase.rawQuery(
            "SELECT id, generation FROM tracks WHERE id LIKE 'device:%'", null,
        ).use { cursor ->
            buildMap { while (cursor.moveToNext()) put(cursor.getString(0), cursor.getLong(1)) }
        }
    }

    override suspend fun forgetMissing(ids: Set<String>, owner: String) = withContext(Dispatchers.IO) {
        dbHelper.writableDatabase.transaction {
            for (id in ids) {
                require(id.startsWith("device:external_primary:"))
                delete("listening", "user_id = ? AND track_id = ?", arrayOf(owner, id))
                delete("playlist_tracks",
                    "track_id = ? AND playlist_id IN (SELECT id FROM playlists WHERE user_id = ?)",
                    arrayOf(id, owner))
                // The cache is shared. Never cascade into another profile's playlist.
                delete("tracks", "id = ? AND NOT EXISTS (SELECT 1 FROM playlist_tracks WHERE track_id = ?)",
                    arrayOf(id, id))
            }
        }
        dbHelper.playlistsChanged()
        dbHelper.historyChanged()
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
                            db.insertOrThrow("tracks", null, values)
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
        track.artistName?.let { name ->
            db.execSQL("UPDATE artists SET name = ? WHERE id = ? AND name <> ?",
                arrayOf(name, track.artistId, name))
        }
        db.execSQL(
            "INSERT OR IGNORE INTO albums (id, title, artist_id, cover_url) VALUES (?, ?, ?, ?)",
            arrayOf(track.albumId, track.albumName ?: track.albumId, track.artistId, track.coverUrl),
        )
        db.execSQL(
            "UPDATE albums SET title = COALESCE(?, title), artist_id = ?, cover_url = ? WHERE id = ?",
            arrayOf(track.albumName, track.artistId, track.coverUrl, track.albumId),
        )
    }

    private fun Cursor.toTrack(): Track {
        val coverUrlIndex = getColumnIndexOrThrow("cover_url")
        val audioUrlIndex = getColumnIndexOrThrow("audio_url")
        return Track(
            id = getString(getColumnIndexOrThrow("id")),
            kind = AudioKind.valueOf(getString(getColumnIndexOrThrow("kind"))),
            source = TrackSource.valueOf(getString(getColumnIndexOrThrow("source"))),
            artistName = getString(getColumnIndexOrThrow("artist_name")),
            albumName = getString(getColumnIndexOrThrow("album_name")),
            folder = getString(getColumnIndexOrThrow("folder")),
            added = getLong(getColumnIndexOrThrow("added")),
            generation = getLong(getColumnIndexOrThrow("generation")),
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
            put("kind", kind.name)
            put("source", source.name)
            put("artist_name", artistName)
            put("album_name", albumName)
            put("folder", folder)
            put("added", added)
            put("generation", generation)
        }
}
