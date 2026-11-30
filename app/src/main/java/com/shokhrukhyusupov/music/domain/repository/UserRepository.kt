package com.shokhrukhyusupov.music.domain.repository

import com.shokhrukhyusupov.music.domain.model.User

interface UserRepository {
    suspend fun getUser(): Result<User>
    suspend fun updateUser(user: User): Result<Unit>
}