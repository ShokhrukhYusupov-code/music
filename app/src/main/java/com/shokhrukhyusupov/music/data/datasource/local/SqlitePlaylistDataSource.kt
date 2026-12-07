package com.shokhrukhyusupov.music.data.datasource.local

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.shokhrukhyusupov.music.data.db.MusicDatabaseHelper
import com.shokhrukhyusupov.music.domain.model.Playlist
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID
import androidx.core.database.sqlite.transaction

class SqlitePlaylistDataSource(
    private val dbHelper: MusicDatabaseHelper,
) {

    suspend fun getPlaylistsForUser(userId: String): Result<List<Playlist>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val db = dbHelper.readableDatabase
                val sql = """
                    SELECT id, user_id, title, description, cover_url
                    FROM playlists
                    WHERE user_id = ?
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

    // Пагинация для локальных плейлистов (Lazy Loading / Performance)
    suspend fun getPlaylistsForUserPaginated(
        userId: String,
        limit: Int,
        offset: Int
    ): Result<List<Playlist>> = withContext(Dispatchers.IO) {
        runCatching {
            val db = dbHelper.readableDatabase
            val sql = """
                SELECT id, user_id, title, description, cover_url
                FROM playlists
                WHERE user_id = ?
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

    suspend fun createPlaylist(userId: String, title: String, description: String?, coverUrl: String?): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val db = dbHelper.writableDatabase
                val values = ContentValues().apply {
                    put("id", UUID.randomUUID().toString())
                    put("user_id", userId)
                    put("title", title)
                    put("description", description)
                    if (coverUrl != null) {
                        put("cover_url", coverUrl)
                    } else {
                        putNull("cover_url")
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
                    for ((id, userId, title, description, coverUrl) in playlists) {
                        val values = ContentValues().apply {
                            put("id", id)
                            put("user_id", userId)
                            put("title", title)
                            put("description", description)
                            if (coverUrl != null) {
                                put("cover_url", coverUrl)
                            } else {
                                putNull("cover_url")
                            }
                        }
                        insertWithOnConflict(
                            "playlists",
                            null,
                            values,
                            SQLiteDatabase.CONFLICT_IGNORE
                        )
                    }
                }
                Unit
            }
        }

    suspend fun getPlaylistById(playlistId: String): Result<Playlist> =
        withContext(Dispatchers.IO) {
            runCatching {
                val db = dbHelper.readableDatabase
                val sql = """
                    SELECT id, user_id, title, description, cover_url
                    FROM playlists
                    WHERE id = ?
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
        val sql = "SELECT track_id FROM playlist_tracks WHERE playlist_id = ? ORDER BY position ASC"
        db.rawQuery(sql, arrayOf(playlistId)).use { cursor ->
            val trackIds = mutableListOf<String>()
            while (cursor.moveToNext()) {
                trackIds += cursor.getString(0)
            }
            return trackIds
        }
    }

    suspend fun addTrackToPlaylist(playlistId: String, trackId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val db = dbHelper.writableDatabase
                db.transaction {
                    // Узнаем текущее количество треков, чтобы поставить новый в самый конец (position)
                    val countQuery = "SELECT COUNT(*) FROM playlist_tracks WHERE playlist_id = ?"
                    val currentCount = db.compileStatement(countQuery).use { stmt ->
                        stmt.bindString(1, playlistId)
                        stmt.simpleQueryForLong().toInt()
                    }

                    val values = ContentValues().apply {
                        put("playlist_id", playlistId)
                        put("track_id", trackId)
                        put("position", currentCount)
                    }
                    // Используем CONFLICT_IGNORE, чтобы трек не дублировался в плейлисте
                    insertWithOnConflict("playlist_tracks", null, values, SQLiteDatabase.CONFLICT_IGNORE)
                }
                Unit
            }
        }

    suspend fun removeTrackFromPlaylist(playlistId: String, trackId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val db = dbHelper.writableDatabase
                db.delete(
                    "playlist_tracks",
                    "playlist_id = ? AND track_id = ?",
                    arrayOf(playlistId, trackId)
                )
                Unit
            }
        }

    suspend fun deletePlaylist(playlistId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val db = dbHelper.writableDatabase
                db.transaction {
                    // Благодаря ON DELETE CASCADE в базе, при удалении плейлиста
                    // записи из playlist_tracks удалятся автоматически.
                    db.delete("playlists", "id = ?", arrayOf(playlistId))
                }
                Unit
            }
        }

    private fun Cursor.toPlaylist(trackIds: List<String>): Playlist {
        val descriptionIndex = getColumnIndexOrThrow("description")
        val coverUrlIndex = getColumnIndexOrThrow("cover_url")
        return Playlist(
            id = getString(getColumnIndexOrThrow("id")),
            userId = getString(getColumnIndexOrThrow("user_id")),
            title = getString(getColumnIndexOrThrow("title")),
            description = if (isNull(descriptionIndex)) null else getString(descriptionIndex),
            coverUrl = if (isNull(coverUrlIndex)) null else getString(coverUrlIndex),
            trackIds = trackIds,
        )
    }
}