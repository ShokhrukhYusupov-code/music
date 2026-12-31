package com.shokhrukhyusupov.music.data.datasource.local

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import androidx.core.database.sqlite.transaction
import com.shokhrukhyusupov.music.data.db.MusicDatabaseHelper
import com.shokhrukhyusupov.music.domain.model.Playlist
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID

class SqlitePlaylistDataSource(
    private val dbHelper: MusicDatabaseHelper,
) {

    suspend fun getLibraryEntries(userId: String): Result<List<Playlist>> =
        withContext(Dispatchers.IO) {
            runCatching {
                dbHelper.readableDatabase.rawQuery(
                    "SELECT id, user_id, title, description, cover_uri FROM playlists WHERE user_id = ? ORDER BY rowid DESC",
                    arrayOf(userId),
                ).use { cursor ->
                    buildList {
                        while (cursor.moveToNext()) add(cursor.toPlaylist(emptyList()))
                    }
                }
            }
        }

    suspend fun getPlaylistsForUser(userId: String): Result<List<Playlist>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val db = dbHelper.readableDatabase
                val sql = """
                    SELECT id, user_id, title, description, cover_uri
                    FROM playlists
                    WHERE user_id = ?
                    ORDER BY rowid DESC
                """.trimIndent()

                db.rawQuery(sql, arrayOf(userId)).use { cursor ->
                    val playlists = mutableListOf<Playlist>()
                    while (cursor.moveToNext()) {
                        val playlistId = cursor.getString(cursor.getColumnIndexOrThrow("id"))
                        val trackIds = getTrackIdsForPlaylist(db, playlistId)
                        playlists += cursor.toPlaylist(trackIds)
                    }
                    playlists
                }
            }
        }

    suspend fun getPlaylistsForUserPaginated(
        userId: String,
        limit: Int,
        offset: Int
    ): Result<List<Playlist>> = withContext(Dispatchers.IO) {
        runCatching {
            val db = dbHelper.readableDatabase
            val sql = """
                SELECT id, user_id, title, description, cover_uri
                FROM playlists
                WHERE user_id = ?
                ORDER BY rowid DESC
                LIMIT ? OFFSET ?
            """.trimIndent()

            db.rawQuery(sql, arrayOf(userId, limit.toString(), offset.toString())).use { cursor ->
                val playlists = mutableListOf<Playlist>()
                while (cursor.moveToNext()) {
                    val playlistId = cursor.getString(cursor.getColumnIndexOrThrow("id"))
                    val trackIds = getTrackIdsForPlaylist(db, playlistId)
                    playlists += cursor.toPlaylist(trackIds)
                }
                playlists
            }
        }
    }

    suspend fun createPlaylist(
        id: String = UUID.randomUUID().toString(),
        userId: String,
        title: String,
        description: String?,
        coverUri: String?,
    ): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val db = dbHelper.writableDatabase
                val values = ContentValues().apply {
                    put("id", id)
                    put("user_id", userId)
                    put("title", title)
                    put("description", description)
                    if (coverUri != null) {
                        put("cover_uri", coverUri)
                    } else {
                        putNull("cover_uri")
                    }
                }
                db.insertOrThrow("playlists", null, values)
                Unit
            }
        }

    suspend fun savePlaylists(playlists: List<Playlist>): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val db = dbHelper.writableDatabase
                db.transaction {
                    for ((id, userId, title, description, coverUri) in playlists) {
                        val values = ContentValues().apply {
                            put("id", id)
                            put("user_id", userId)
                            put("title", title)
                            put("description", description)
                            if (coverUri != null) {
                                put("cover_uri", coverUri)
                            } else {
                                putNull("cover_uri")
                            }
                        }
                        val updatedRows = update(
                            "playlists",
                            values,
                            "id = ?",
                            arrayOf(id),
                        )
                        if (updatedRows == 0) {
                            insertWithOnConflict(
                                "playlists",
                                null,
                                values,
                                SQLiteDatabase.CONFLICT_IGNORE,
                            )
                        }
                    }
                }
            }
        }

    suspend fun getPlaylistById(playlistId: String): Result<Playlist> =
        withContext(Dispatchers.IO) {
            runCatching {
                val db = dbHelper.readableDatabase
                val sql = """
                    SELECT id, user_id, title, description, cover_uri
                    FROM playlists
                    WHERE id = ?
                    LIMIT 1
                """.trimIndent()

                db.rawQuery(sql, arrayOf(playlistId)).use { cursor ->
                    if (cursor.moveToFirst()) {
                        val trackIds = getTrackIdsForPlaylist(db, playlistId)
                        cursor.toPlaylist(trackIds)
                    } else {
                        throw NoSuchElementException("Плейлист с id=$playlistId не найден в локальной базе")
                    }
                }
            }
        }

    private fun getTrackIdsForPlaylist(db: SQLiteDatabase, playlistId: String): List<String> {
        val sql = """
            SELECT track_id
            FROM playlist_tracks
            WHERE playlist_id = ?
            ORDER BY position ASC
        """.trimIndent()
        db.rawQuery(sql, arrayOf(playlistId)).use { cursor ->
            val trackIds = mutableListOf<String>()
            while (cursor.moveToNext()) {
                trackIds += cursor.getString(0)
            }
            return trackIds
        }
    }

    suspend fun addTracksToPlaylist(playlistId: String, trackIds: Set<String>): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val db = dbHelper.writableDatabase
                db.transaction {
                    var position = rawQuery(
                        "SELECT COALESCE(MAX(position) + 1, 0) FROM playlist_tracks WHERE playlist_id = ?",
                        arrayOf(playlistId),
                    ).use { cursor ->
                        cursor.moveToFirst()
                        cursor.getLong(0)
                    }
                    compileStatement(
                        "INSERT OR IGNORE INTO playlist_tracks (playlist_id, track_id, position) VALUES (?, ?, ?)",
                    ).use { insert ->
                        insert.bindString(1, playlistId)
                        for (trackId in trackIds) {
                            insert.bindString(2, trackId)
                            insert.bindLong(3, position)
                            if (insert.executeInsert() != -1L) position++
                        }
                    }
                }
            }
        }

    suspend fun removeTrackFromPlaylist(playlistId: String, trackId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val db = dbHelper.writableDatabase
                db.delete(
                    "playlist_tracks",
                    "playlist_id = ? AND track_id = ?",
                    arrayOf(playlistId, trackId),
                )
                Unit
            }
        }

    suspend fun deletePlaylist(playlistId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val db = dbHelper.writableDatabase
                db.transaction {
                    db.delete("playlists", "id = ?", arrayOf(playlistId))
                }
                Unit
            }
        }

    private fun Cursor.toPlaylist(trackIds: List<String>): Playlist {
        val descriptionIndex = getColumnIndexOrThrow("description")
        val coverUriIndex = getColumnIndexOrThrow("cover_uri")
        return Playlist(
            id = getString(getColumnIndexOrThrow("id")),
            userId = getString(getColumnIndexOrThrow("user_id")),
            title = getString(getColumnIndexOrThrow("title")),
            description = if (isNull(descriptionIndex)) null else getString(descriptionIndex),
            coverUri = if (isNull(coverUriIndex)) null else getString(coverUriIndex),
            trackIds = trackIds,
        )
    }
}