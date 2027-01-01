package com.shokhrukhyusupov.music

import android.database.sqlite.SQLiteDatabase
import androidx.test.platform.app.InstrumentationRegistry
import com.shokhrukhyusupov.music.data.db.MusicDatabaseHelper
import org.junit.Assert.*
import org.junit.Test

class UpgradePathTest {
    @Test fun reopenOldFilesWithForeignKeys() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        for (version in listOf(2, 3, 4, 5, 8)) {
            val name = "upgrade-$version-${System.nanoTime()}.db"
            try {
                context.openOrCreateDatabase(name, 0, null).use { db ->
                    db.setForeignKeyConstraintsEnabled(true)
                    db.execSQL("CREATE TABLE artists(id TEXT PRIMARY KEY, name TEXT NOT NULL)")
                    db.execSQL("CREATE TABLE albums(id TEXT PRIMARY KEY, title TEXT NOT NULL, artist_id TEXT REFERENCES artists(id), cover_url TEXT)")
                    val audio = if (version >= 3) ", audio_url TEXT" else ""
                    db.execSQL("""CREATE TABLE tracks(id TEXT PRIMARY KEY, title TEXT NOT NULL,
                        artist_id TEXT REFERENCES artists(id), album_id TEXT REFERENCES albums(id),
                        duration INTEGER, cover_url TEXT $audio)""")
                    db.execSQL("INSERT INTO artists VALUES ('a','Artist')")
                    db.execSQL("INSERT INTO albums VALUES ('b','Album','a',NULL)")
                    db.execSQL("INSERT INTO tracks(id,title,artist_id,album_id,duration) VALUES ('x','X','a','b',1),('y','Y','a','b',2)")
                    if (version >= 4) addPlaylists(db, version)
                    if (version == 8) {
                        // Use the historical v5 to v8 steps before closing the file.
                        MusicDatabaseHelper(context, null).use { it.onUpgrade(db, 5, 8) }
                    }
                    db.version = version
                }
                MusicDatabaseHelper(context, name).use { helper ->
                    val db = helper.writableDatabase
                    assertEquals(9, db.version)
                    db.rawQuery("PRAGMA foreign_key_check", null).use { assertEquals(0, it.count) }
                    db.rawQuery("SELECT audio_url, generation, kind FROM tracks", null).use { assertEquals(2, it.count) }
                    db.rawQuery("SELECT avatar_url FROM artists", null).use { assertEquals(1, it.count) }
                    if (version >= 4) {
                        db.rawQuery("SELECT cover_uri FROM playlists", null).use {
                            assertTrue(it.moveToFirst())
                            assertEquals("cover", it.getString(0))
                        }
                        db.rawQuery("SELECT track_id FROM playlist_tracks ORDER BY position", null).use {
                            assertTrue(it.moveToFirst())
                            assertEquals("y", it.getString(0))
                            assertTrue(it.moveToNext())
                            assertEquals("x", it.getString(0))
                        }
                    }
                }
            } finally {
                context.deleteDatabase(name)
            }
        }
    }

    private fun addPlaylists(db: SQLiteDatabase, version: Int) {
        val cover = if (version == 4) "cover_url" else "cover_uri"
        db.execSQL("CREATE TABLE playlists(id TEXT PRIMARY KEY, user_id TEXT, title TEXT, description TEXT, $cover TEXT)")
        db.execSQL("""CREATE TABLE playlist_tracks(playlist_id TEXT REFERENCES playlists(id) ON DELETE CASCADE,
            track_id TEXT REFERENCES tracks(id) ON DELETE CASCADE, position INTEGER NOT NULL,
            PRIMARY KEY(playlist_id,track_id))""")
        db.execSQL("INSERT INTO playlists VALUES ('p','one','List',NULL,'cover')")
        db.execSQL("INSERT INTO playlist_tracks VALUES ('p','x',1),('p','y',0)")
    }
}
