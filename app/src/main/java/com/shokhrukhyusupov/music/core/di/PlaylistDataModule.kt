package com.shokhrukhyusupov.music.core.di

import com.shokhrukhyusupov.music.data.datasource.local.SqlitePlaylistDataSource
import com.shokhrukhyusupov.music.data.db.MusicDatabaseHelper
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object PlaylistDataModule {

    @Provides
    @Singleton
    fun provideSqlitePlaylistDataSource(
        dbHelper: MusicDatabaseHelper
    ): SqlitePlaylistDataSource {
        return SqlitePlaylistDataSource(dbHelper)
    }
}
