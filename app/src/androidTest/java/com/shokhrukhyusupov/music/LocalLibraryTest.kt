package com.shokhrukhyusupov.music

import androidx.test.platform.app.InstrumentationRegistry
import com.shokhrukhyusupov.music.data.db.MusicDatabaseHelper
import com.shokhrukhyusupov.music.data.datasource.local.SqlitePlaylistDataSource
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class LocalLibraryTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test fun upgradePreservesOwnersCoversAndOrder() {
        MusicDatabaseHelper(context, null).use { helper ->
            val db = helper.writableDatabase
            db.execSQL("DROP TABLE playlist_tracks")
            db.execSQL("DROP TABLE playlists")
            db.execSQL("DROP TABLE listening")
            db.execSQL("DROP TABLE tracks")
            db.execSQL("DROP TABLE albums")
            db.execSQL("DROP TABLE artists")
            db.execSQL("CREATE TABLE artists(id TEXT PRIMARY KEY NOT NULL, name TEXT NOT NULL)")
            db.execSQL("""CREATE TABLE tracks(id TEXT PRIMARY KEY, title TEXT NOT NULL,
                artist_id TEXT NOT NULL, album_id TEXT NOT NULL, duration INTEGER, cover_url TEXT, audio_url TEXT)""")
            db.execSQL("INSERT INTO tracks VALUES ('device:external:1', 'Test', 'a', 'b', 10, NULL, NULL)")
            db.execSQL("CREATE TABLE playlists(id TEXT PRIMARY KEY, user_id TEXT, title TEXT, description TEXT, cover_url TEXT)")
            db.execSQL("CREATE TABLE playlist_tracks(playlist_id TEXT REFERENCES playlists(id) ON DELETE CASCADE, track_id TEXT, position INTEGER)")
            db.execSQL("INSERT INTO playlists VALUES ('a','one','A',NULL,'cover'),('b','two','B',NULL,NULL)")
            db.execSQL("INSERT INTO playlist_tracks VALUES ('a','x',2),('a','y',1),('b','z',1)")
            helper.onUpgrade(db, 4, MusicDatabaseHelper.DATABASE_VERSION)
            db.rawQuery("SELECT source,kind,generation FROM tracks", null).use {
                assertTrue(it.moveToFirst())
                assertEquals("DEVICE", it.getString(0))
                assertEquals("MUSIC", it.getString(1))
                assertEquals(0L, it.getLong(2))
            }
            val source = SqlitePlaylistDataSource(helper)
            runBlocking {
                val a = source.getPlaylistById("a", "one").getOrThrow()
                assertEquals("cover", a.coverUri)
                assertEquals(listOf("y", "x"), a.trackIds)
                assertNull(source.getPlaylistById("b", "two").getOrThrow().coverUri)
                assertTrue(source.getPlaylistById("a", "two").isFailure)
                assertTrue(source.addTracksToPlaylist("a", setOf("z"), "two").isFailure)
                assertTrue(source.removeTrackFromPlaylist("a", "y", "two").isFailure)
                assertTrue(source.deletePlaylist("a", "two").isFailure)
                assertEquals(a, source.getPlaylistById("a", "one").getOrThrow())
                source.removeTrackFromPlaylist("a", "y", "one").getOrThrow()
                assertEquals(listOf("x"), source.getPlaylistById("a", "one").getOrThrow().trackIds)
            }
            db.rawQuery("PRAGMA foreign_key_check", null).use { assertEquals(0, it.count) }
        }
    }
}
