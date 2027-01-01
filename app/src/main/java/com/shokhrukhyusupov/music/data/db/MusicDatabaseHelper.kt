package com.shokhrukhyusupov.music.data.db

import android.content.Context
import kotlinx.coroutines.flow.update
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class MusicDatabaseHelper(
    context: Context,
    name: String? = DATABASE_NAME,
) : SQLiteOpenHelper(context, name, null, DATABASE_VERSION), java.io.Closeable {

    private val historyChanges = kotlinx.coroutines.flow.MutableStateFlow(0L)
    internal val historyRevision: kotlinx.coroutines.flow.StateFlow<Long> = historyChanges
    internal fun historyChanged() = historyChanges.update { it + 1 }

    private val revisions = kotlinx.coroutines.flow.MutableStateFlow(0L)
    internal val playlistRevision: kotlinx.coroutines.flow.StateFlow<Long> = revisions

    internal fun playlistsChanged() {
        revisions.update { it + 1 }
    }

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        // В SQLite внешние ключи выключены по умолчанию — включаем их явно
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE artists (
                id TEXT PRIMARY KEY NOT NULL,
                name TEXT NOT NULL,
                avatar_url TEXT
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE albums (
                id TEXT PRIMARY KEY NOT NULL,
                title TEXT NOT NULL,
                artist_id TEXT NOT NULL,
                cover_url TEXT,
                FOREIGN KEY (artist_id) REFERENCES artists(id) ON DELETE CASCADE
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE tracks (
                id TEXT PRIMARY KEY NOT NULL,
                title TEXT NOT NULL,
                artist_id TEXT NOT NULL,
                album_id TEXT NOT NULL,
                duration INTEGER NOT NULL,
                cover_url TEXT,
                audio_url TEXT,
                FOREIGN KEY (artist_id) REFERENCES artists(id) ON DELETE CASCADE,
                FOREIGN KEY (album_id) REFERENCES albums(id) ON DELETE CASCADE
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE playlists (
                id TEXT PRIMARY KEY NOT NULL,
                user_id TEXT NOT NULL,
                title TEXT NOT NULL,
                description TEXT,
                cover_uri TEXT
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE playlist_tracks (
                playlist_id TEXT NOT NULL,
                track_id TEXT NOT NULL,
                position INTEGER NOT NULL,
                PRIMARY KEY (playlist_id, track_id),
                FOREIGN KEY (playlist_id) REFERENCES playlists(id) ON DELETE CASCADE,
                FOREIGN KEY (track_id) REFERENCES tracks(id) ON DELETE CASCADE
            )
            """.trimIndent()
        )

        addDeviceMetadata(db)
        addKind(db)
        createListening(db)
        db.execSQL("CREATE INDEX idx_tracks_artist_id ON tracks(artist_id)")
        db.execSQL("CREATE INDEX idx_tracks_album_id ON tracks(album_id)")
        db.execSQL("CREATE INDEX idx_playlists_user_id ON playlists(user_id)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 3) {
            db.execSQL("ALTER TABLE tracks ADD COLUMN audio_url TEXT")
        }

        if (oldVersion < 4) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS playlists (
                    id TEXT PRIMARY KEY NOT NULL,
                    user_id TEXT NOT NULL,
                    title TEXT NOT NULL,
                    description TEXT,
                    cover_url TEXT
                )
                """.trimIndent()
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS playlist_tracks (
                    playlist_id TEXT NOT NULL,
                    track_id TEXT NOT NULL,
                    position INTEGER NOT NULL,
                    PRIMARY KEY (playlist_id, track_id),
                    FOREIGN KEY (playlist_id) REFERENCES playlists(id) ON DELETE CASCADE,
                    FOREIGN KEY (track_id) REFERENCES tracks(id) ON DELETE CASCADE
                )
                """.trimIndent()
            )

            db.execSQL("CREATE INDEX IF NOT EXISTS idx_playlists_user_id ON playlists(user_id)")
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_playlist_tracks_playlist ON playlist_tracks(playlist_id)")
        }

        if (oldVersion < 5) {
            // SQLite before 3.25 cannot rename columns. Keep the nullable legacy column
            // so the parent table and its cascading foreign keys stay intact.
            db.execSQL("ALTER TABLE playlists ADD COLUMN cover_uri TEXT")
            db.execSQL("UPDATE playlists SET cover_uri = cover_url")
        }
        if (oldVersion < 6 && newVersion >= 6) addDeviceMetadata(db)
        if (oldVersion < 7 && newVersion >= 7) addKind(db)
        if (oldVersion < 8 && newVersion >= 8) createListening(db)
        if (oldVersion < 9 && newVersion >= 9) {
            db.execSQL("ALTER TABLE artists ADD COLUMN avatar_url TEXT")
            db.execSQL("DROP INDEX IF EXISTS idx_playlist_tracks_playlist")
        }
    }

    private fun createListening(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE listening (
                user_id TEXT NOT NULL,
                track_id TEXT NOT NULL,
                plays INTEGER NOT NULL,
                last_play INTEGER NOT NULL,
                favorite INTEGER NOT NULL,
                PRIMARY KEY(user_id, track_id)
            )
        """.trimIndent())
    }

    private fun addKind(db: SQLiteDatabase) {
        db.execSQL("ALTER TABLE tracks ADD COLUMN kind TEXT NOT NULL DEFAULT 'MUSIC'")
    }

    private fun addDeviceMetadata(db: SQLiteDatabase) {
        db.execSQL("ALTER TABLE tracks ADD COLUMN source TEXT NOT NULL DEFAULT 'REMOTE'")
        db.execSQL("ALTER TABLE tracks ADD COLUMN artist_name TEXT")
        db.execSQL("ALTER TABLE tracks ADD COLUMN album_name TEXT")
        db.execSQL("ALTER TABLE tracks ADD COLUMN folder TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE tracks ADD COLUMN added INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE tracks ADD COLUMN generation INTEGER NOT NULL DEFAULT 0")
        db.execSQL("UPDATE tracks SET source = 'DEVICE' WHERE id LIKE 'device:%'")
        db.execSQL("CREATE INDEX idx_playlist_order ON playlist_tracks(playlist_id, position)")
        db.execSQL("DROP INDEX IF EXISTS idx_playlist_tracks_playlist")
    }

    companion object {
        const val DATABASE_NAME = "music_app.db"
        const val DATABASE_VERSION = 9
    }
}
