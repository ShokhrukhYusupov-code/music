package com.shokhrukhyusupov.music.data.repository

import com.shokhrukhyusupov.music.domain.repository.AuthRepository
import javax.inject.Inject

class AuthRepositoryImpl @Inject constructor() : AuthRepository {
    private fun unavailable() = Result.failure<Unit>(UnsupportedOperationException("Local playback only"))
    override suspend fun login(phone: String, password: String) = unavailable()
    override suspend fun register(phone: String, password: String) = unavailable()
    override suspend fun guest() = Unit
    override suspend fun logout() = Unit
}
