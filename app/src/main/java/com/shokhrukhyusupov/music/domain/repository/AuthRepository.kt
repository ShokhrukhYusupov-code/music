package com.shokhrukhyusupov.music.domain.repository

interface AuthRepository {
    suspend fun login(phone: String, password: String): Result<Unit>
    suspend fun register(phone: String, password: String): Result<Unit>
    suspend fun guest()
    suspend fun logout()
}
