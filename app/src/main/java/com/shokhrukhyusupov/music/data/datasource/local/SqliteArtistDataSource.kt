package com.shokhrukhyusupov.music.data.datasource.local

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.shokhrukhyusupov.music.data.db.MusicDatabaseHelper
import com.shokhrukhyusupov.music.domain.model.Artist
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

class SqliteArtistDataSource @Inject constructor(
    private val dbHelper: MusicDatabaseHelper,
) : LocalArtistDataSource {

    override suspend fun getArtists(): Result<List<Artist>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val db = dbHelper.readableDatabase
                db.rawQuery("SELECT id, name FROM artists", null).use { cursor ->
                    val artists = mutableListOf<Artist>()
                    while (cursor.moveToNext()) {
                        artists += cursor.toArtist()
                    }
                    artists
                }
            }
        }

    override suspend fun getArtistById(id: String): Result<Artist> =
        withContext(Dispatchers.IO) {
            runCatching {
                val db = dbHelper.readableDatabase
                db.rawQuery(
                    "SELECT id, name FROM artists WHERE id = ? LIMIT 1",
                    arrayOf(id),
                ).use { cursor ->
                    if (!cursor.moveToFirst()) {
                        throw NoSuchElementException("Artist with id=$id not found")
                    }
                    cursor.toArtist()
                }
            }
        }

    override suspend fun saveArtists(artists: List<Artist>): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val db = dbHelper.writableDatabase
                db.beginTransaction()
                try {
                    for (artist in artists) {
                        val values = artist.toContentValues()
                        val updated = db.update(
                            "artists",
                            values,
                            "id = ?",
                            arrayOf(artist.id),
                        )
                        if (updated == 0) {
                            db.insertWithOnConflict(
                                "artists",
                                null,
                                values,
                                SQLiteDatabase.CONFLICT_REPLACE,
                            )
                        }
                    }
                    db.setTransactionSuccessful()
                } finally {
                    db.endTransaction()
                }
            }
        }

    private fun Cursor.toArtist(): Artist {
        val avatarIndex = getColumnIndex("avatar_url")
        return Artist(
            id = getString(getColumnIndexOrThrow("id")),
            name = getString(getColumnIndexOrThrow("name")),
            avatarUrl = if (avatarIndex >= 0 && !isNull(avatarIndex)) {
                getString(avatarIndex)
            } else {
                null
            },
        )
    }

    private fun Artist.toContentValues(): ContentValues = ContentValues().apply {
        put("id", id)
        put("name", name)
    }
}
