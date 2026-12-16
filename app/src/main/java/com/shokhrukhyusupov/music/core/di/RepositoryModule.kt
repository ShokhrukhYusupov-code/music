package com.shokhrukhyusupov.music.core.di

import com.shokhrukhyusupov.music.data.datasource.local.DataStoreSettingsDataSource
import com.shokhrukhyusupov.music.data.datasource.local.LocalArtistDataSource
import com.shokhrukhyusupov.music.data.datasource.local.LocalSettingsDataSource
import com.shokhrukhyusupov.music.data.datasource.local.LocalTrackDataSource
import com.shokhrukhyusupov.music.data.datasource.local.SqliteArtistDataSource
import com.shokhrukhyusupov.music.data.datasource.local.SqliteTrackDataSource
import com.shokhrukhyusupov.music.data.datasource.remote.RemoteArtistDataSource
import com.shokhrukhyusupov.music.data.datasource.remote.RemoteTrackDataSource
import com.shokhrukhyusupov.music.data.datasource.remote.StubRemoteArtistDataSource
import com.shokhrukhyusupov.music.data.datasource.remote.StubRemoteTrackDataSource
import com.shokhrukhyusupov.music.data.repository.ArtistRepositoryImpl
import com.shokhrukhyusupov.music.data.repository.AuthRepositoryImpl
import com.shokhrukhyusupov.music.data.repository.PlaylistRepositoryImpl
import com.shokhrukhyusupov.music.data.repository.SettingsRepositoryImpl
import com.shokhrukhyusupov.music.data.repository.TrackRepositoryImpl
import com.shokhrukhyusupov.music.data.repository.UserRepositoryImpl
import com.shokhrukhyusupov.music.domain.repository.ArtistRepository
import com.shokhrukhyusupov.music.domain.repository.AuthRepository
import com.shokhrukhyusupov.music.domain.repository.PlaylistRepository
import com.shokhrukhyusupov.music.domain.repository.SettingsRepository
import com.shokhrukhyusupov.music.domain.repository.TrackRepository
import com.shokhrukhyusupov.music.domain.repository.UserRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindAuthRepository(
        impl: AuthRepositoryImpl,
    ): AuthRepository

    @Binds
    @Singleton
    abstract fun bindUserRepository(
        impl: UserRepositoryImpl,
    ): UserRepository

    @Binds
    @Singleton
    abstract fun bindLocalTrackDataSource(
        impl: SqliteTrackDataSource,
    ): LocalTrackDataSource

    @Binds
    @Singleton
    abstract fun bindRemoteTrackDataSource(
        impl: StubRemoteTrackDataSource,
    ): RemoteTrackDataSource

    @Binds
    @Singleton
    abstract fun bindTrackRepository(
        impl: TrackRepositoryImpl,
    ): TrackRepository

    @Binds
    @Singleton
    abstract fun bindLocalArtistDataSource(
        impl: SqliteArtistDataSource,
    ): LocalArtistDataSource

    @Binds
    @Singleton
    abstract fun bindRemoteArtistDataSource(
        impl: StubRemoteArtistDataSource,
    ): RemoteArtistDataSource

    @Binds
    @Singleton
    abstract fun bindArtistRepository(
        impl: ArtistRepositoryImpl,
    ): ArtistRepository

    @Binds
    @Singleton
    abstract fun bindSettingsDataSource(
        implementation: DataStoreSettingsDataSource,
    ): LocalSettingsDataSource

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(
        implementation: SettingsRepositoryImpl,
    ): SettingsRepository

    @Binds
    @Singleton
    abstract fun bindPlaylistRepository(
        playlistRepositoryImpl: PlaylistRepositoryImpl,
    ): PlaylistRepository
}
