package com.shokhrukhyusupov.music.domain.managers

import com.shokhrukhyusupov.music.domain.repository.SecureStorage
import javax.inject.Inject

class SessionManager @Inject constructor(private val storage: SecureStorage) {
    suspend fun initialize() = storage.initialize()
}
