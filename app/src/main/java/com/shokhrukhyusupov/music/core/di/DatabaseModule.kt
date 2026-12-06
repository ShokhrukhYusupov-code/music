package com.shokhrukhyusupov.music.core.di

import android.content.Context
import com.shokhrukhyusupov.music.data.datasource.local.SqliteTrackDataSource
import com.shokhrukhyusupov.music.data.db.MusicDatabaseHelper
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideMusicDatabaseHelper(
        @ApplicationContext context: Context,
    ): MusicDatabaseHelper = MusicDatabaseHelper(context)

    @Provides
    @Singleton
    fun provideSqliteTrackDataSource(
        dbHelper: MusicDatabaseHelper,
    ): SqliteTrackDataSource = SqliteTrackDataSource(dbHelper)
}