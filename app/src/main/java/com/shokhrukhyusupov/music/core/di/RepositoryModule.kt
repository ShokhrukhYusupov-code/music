package com.shokhrukhyusupov.music.core.di

import com.shokhrukhyusupov.music.data.repository.AuthRepositoryImpl
import com.shokhrukhyusupov.music.data.repository.TrackRepositoryImpl
import com.shokhrukhyusupov.music.domain.repository.AuthRepository
import com.shokhrukhyusupov.music.domain.repository.TrackRepository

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
        impl: AuthRepositoryImpl
    ): AuthRepository

    @Binds
    @Singleton
    abstract fun bindTrackRepository(
        impl: TrackRepositoryImpl
    ): TrackRepository
}