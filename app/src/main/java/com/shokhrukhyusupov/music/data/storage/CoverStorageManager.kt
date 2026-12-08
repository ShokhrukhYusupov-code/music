package com.shokhrukhyusupov.music.data.storage

import android.content.Context
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton
import androidx.core.net.toUri

@Singleton
class CoverStorageManager @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val coversDir: File
        get() = File(context.filesDir, "covers").apply {
            if (!exists()) mkdirs()
        }

    fun getLocalCoverFile(playlistId: String): File =
        File(coversDir, "cover_$playlistId.jpg")

    /**
     * Копирует изображение из выбранного content:// URI (Photo Picker)
     * в постоянное локальное хранилище приложения и возвращает локальный Uri в виде строки.
     */
    suspend fun copyFromUri(playlistId: String, sourceUri: Uri): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val destFile = getLocalCoverFile(playlistId)
                val inputStream = context.contentResolver.openInputStream(sourceUri)
                    ?: throw IllegalStateException("Не удалось открыть поток для URI: $sourceUri")

                inputStream.use { input ->
                    FileOutputStream(destFile).use { output ->
                        input.copyTo(output)
                    }
                }
                Uri.fromFile(destFile).toString()
            }
        }

    /**
     * Если сервер вернул удалённый URL (http/https), а локального файла нет
     * (например, после переустановки приложения), скачивает файл в локальное хранилище.
     */
    suspend fun syncFromRemoteIfNeeded(
        playlistId: String,
        remoteOrLocalUri: String?,
    ): String? = withContext(Dispatchers.IO) {
        if (remoteOrLocalUri.isNullOrBlank()) return@withContext null

        val localFile = getLocalCoverFile(playlistId)
        val isRemoteUrl = remoteOrLocalUri.startsWith("http://", ignoreCase = true) ||
                remoteOrLocalUri.startsWith("https://", ignoreCase = true)

        if (isRemoteUrl) {
            return@withContext runCatching {
                URL(remoteOrLocalUri).openStream().use { input ->
                    FileOutputStream(localFile).use { output ->
                        input.copyTo(output)
                    }
                }
                Uri.fromFile(localFile).toString()
            }.getOrDefault(remoteOrLocalUri)
        }

        // Если это локальный путь/URI — проверяем, существует ли файл
        val filePath = remoteOrLocalUri.toUri().path
        if (filePath != null && File(filePath).exists()) {
            remoteOrLocalUri
        } else {
            null
        }
    }

    suspend fun deleteCover(playlistId: String) = withContext(Dispatchers.IO) {
        val file = getLocalCoverFile(playlistId)
        if (file.exists()) {
            file.delete()
        }
    }
}