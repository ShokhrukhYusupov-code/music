package com.shokhrukhyusupov.music.data.db

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class MusicDatabaseHelper(
    context: Context,
) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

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
                name TEXT NOT NULL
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
                cover_url TEXT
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

        db.execSQL("CREATE INDEX idx_tracks_artist_id ON tracks(artist_id)")
        db.execSQL("CREATE INDEX idx_tracks_album_id ON tracks(album_id)")
        db.execSQL("CREATE INDEX idx_playlists_user_id ON playlists(user_id)")
        db.execSQL("CREATE INDEX idx_playlist_tracks_playlist ON playlist_tracks(playlist_id)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 3) {
            db.execSQL("ALTER TABLE tracks ADD COLUMN audio_url TEXT")
        }

        // Если таблицы playlists появились в версии 4 (или выше), или если мы хотим
        // гарантировать их наличие при обновлении с любой старой версии:
        if (oldVersion < 4) { // Измените DATABASE_VERSION на 4, если хотите запустить миграцию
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
    }

    companion object {
        const val DATABASE_NAME = "music_app.db"
        const val DATABASE_VERSION = 4
    }
}