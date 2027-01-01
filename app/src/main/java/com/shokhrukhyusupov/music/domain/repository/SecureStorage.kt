package com.shokhrukhyusupov.music.domain.repository

import kotlinx.coroutines.flow.Flow

interface SecureStorage {
    suspend fun initialize()
    suspend fun getUserId(): String
}
