package com.shokhrukhyusupov.music.data.repository

import com.shokhrukhyusupov.music.domain.repository.AuthRepository
import com.shokhrukhyusupov.music.domain.repository.SecureStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val secureStorage: SecureStorage
) : AuthRepository {

    override suspend fun login(phone: String, password: String): Result<Unit> {
        return withContext(Dispatchers.IO) {
            if (phone == "+998904804480" && password == "password") {
                secureStorage.saveTokens(
                    accessToken = "fake_access_token",
                    refreshToken = "fake_refresh_token"
                )
                // Сохраняем userId текущего пользователя (например, фиксированный для демо)
                secureStorage.saveUserId("usr_1")
                Result.success(Unit)
            } else {
                Result.failure(Throwable("Неверный логин или пароль"))
            }
        }
    }

    override suspend fun register(phone: String, password: String): Result<Unit> {
        return withContext(Dispatchers.IO) {
            // При успешной регистрации сохраняем фейковые токены и userId, чтобы пользователь сразу вошел
            secureStorage.saveTokens(
                accessToken = "fake_access_token",
                refreshToken = "fake_refresh_token"
            )
            // Присваиваем новый ID или дефолтный при регистрации
            secureStorage.saveUserId("usr_1")
            Result.success(Unit)
        }
    }

    override suspend fun guest() = secureStorage.saveUserId("guest")

    override suspend fun logout() {
        withContext(Dispatchers.IO) {
            try {
                // Очищаем локальное хранилище (токены и userId удалятся автоматически в clearTokens)
                secureStorage.clearTokens()
            } catch (_: Exception) {
                // Исключения на всякий случай
            }
        }
    }
}