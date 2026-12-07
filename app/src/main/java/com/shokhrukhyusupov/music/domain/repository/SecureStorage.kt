package com.shokhrukhyusupov.music.domain.repository

import kotlinx.coroutines.flow.Flow

interface SecureStorage {
    val accessTokenFlow: Flow<String?>
    suspend fun saveTokens(accessToken: String, refreshToken: String)
    suspend fun clearTokens()
    suspend fun saveUserId(userId: String)
    suspend fun getUserId(): String?
}