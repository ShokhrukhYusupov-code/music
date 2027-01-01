package com.shokhrukhyusupov.music.data.datasource.local

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import androidx.core.database.sqlite.transaction
import com.shokhrukhyusupov.music.data.db.MusicDatabaseHelper
import com.shokhrukhyusupov.music.domain.model.Playlist
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.distinctUntilChanged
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

    fun observePlaylist(id: String, owner: String) = dbHelper.playlistRevision
        .map { getPlaylistById(id, owner) }
        .distinctUntilChanged()

    suspend fun getPlaylistsForUser(userId: String) =
        getPlaylistsForUserPaginated(userId, Int.MAX_VALUE, 0)

    suspend fun getPlaylistsForUserPaginated(
        userId: String,
        limit: Int,
        offset: Int,
    ): Result<List<Playlist>> = withContext(Dispatchers.IO) {
        runCatching {
            require(limit >= 0 && offset >= 0)
            // Read the page and its ordered links from the same snapshot. Keep below
            // the parameter limit on older SQLite builds without sorting a joined result.
            dbHelper.readableDatabase.transaction(exclusive = false) {
                val parents = rawQuery(
                    "SELECT id, user_id, title, description, cover_uri FROM playlists " +
                        "WHERE user_id = ? ORDER BY rowid DESC LIMIT ? OFFSET ?",
                    arrayOf(userId, limit.toString(), offset.toString()),
                ).use { cursor ->
                    buildList { while (cursor.moveToNext()) add(cursor.toPlaylist(emptyList())) }
                }
                val links = parents.associate { it.id to mutableListOf<String>() }
                links.keys.chunked(500).forEach { keys ->
                    val params = keys.joinToString(",") { "?" }
                    rawQuery(
                        "SELECT playlist_id, track_id FROM playlist_tracks INDEXED BY idx_playlist_order " +
                            "WHERE playlist_id IN ($params) ORDER BY playlist_id, position",
                        keys.toTypedArray(),
                    ).use { cursor ->
                        while (cursor.moveToNext()) links.getValue(cursor.getString(0)).add(cursor.getString(1))
                    }
                }
                parents.map { it.copy(trackIds = links.getValue(it.id)) }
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
                dbHelper.playlistsChanged()
            }
        }

    suspend fun getPlaylistById(playlistId: String, userId: String): Result<Playlist> =
        withContext(Dispatchers.IO) {
            runCatching {
                val db = dbHelper.readableDatabase
                val sql = """
                    SELECT id, user_id, title, description, cover_uri
                    FROM playlists
                    WHERE id = ? AND user_id = ?
                    LIMIT 1
                """.trimIndent()

                db.rawQuery(sql, arrayOf(playlistId, userId)).use { cursor ->
                    if (cursor.moveToFirst()) {
                        val trackIds = getTrackIdsForPlaylist(db, playlistId)
                        cursor.toPlaylist(trackIds)
                    } else {
                        throw NoSuchElementException("Playlist unavailable")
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

    suspend fun addTracksToPlaylist(playlistId: String, trackIds: Set<String>, userId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val db = dbHelper.writableDatabase
                db.transaction {
                    rawQuery("SELECT 1 FROM playlists WHERE id = ? AND user_id = ?",
                        arrayOf(playlistId, userId)).use { check(it.moveToFirst()) }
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
                dbHelper.playlistsChanged()
            }
        }

    suspend fun removeTrackFromPlaylist(playlistId: String, trackId: String, userId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val db = dbHelper.writableDatabase
                check(db.delete(
                    "playlist_tracks",
                    "playlist_id = ? AND track_id = ? AND playlist_id IN (SELECT id FROM playlists WHERE user_id = ?)",
                    arrayOf(playlistId, trackId, userId),
                ) == 1)
                dbHelper.playlistsChanged()
            }
        }

    suspend fun deletePlaylist(playlistId: String, userId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val db = dbHelper.writableDatabase
                db.transaction {
                    check(db.delete("playlists", "id = ? AND user_id = ?", arrayOf(playlistId, userId)) == 1)
                }
                dbHelper.playlistsChanged()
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
