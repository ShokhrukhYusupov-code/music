package com.shokhrukhyusupov.music.core.di

import com.shokhrukhyusupov.music.data.datasource.local.SqlitePlaylistDataSource
import com.shokhrukhyusupov.music.data.datasource.remote.RemotePlaylistDataSource
import com.shokhrukhyusupov.music.data.datasource.remote.StubRemotePlaylistDataSource
import com.shokhrukhyusupov.music.data.db.MusicDatabaseHelper
import com.shokhrukhyusupov.music.domain.repository.SecureStorage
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
    fun provideRemotePlaylistDataSource(
        secureStorage: SecureStorage
    ): RemotePlaylistDataSource {
        return StubRemotePlaylistDataSource(secureStorage)
    }

    @Provides
    @Singleton
    fun provideSqlitePlaylistDataSource(
        dbHelper: MusicDatabaseHelper
    ): SqlitePlaylistDataSource {
        return SqlitePlaylistDataSource(dbHelper)
    }
}