package com.shokhrukhyusupov.music.data.storage

import android.content.Context
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.ensureActive
import javax.inject.Inject
import javax.inject.Singleton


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
                require(sourceUri.scheme == "content")
                val destFile = getLocalCoverFile(playlistId)
                val inputStream = context.contentResolver.openInputStream(sourceUri)
                    ?: throw java.io.IOException("Unreadable cover")

                val temp = File.createTempFile("cover", ".tmp", coversDir)
                try {
                    inputStream.use { input ->
                        FileOutputStream(temp).use { output ->
                            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                            var total = 0L
                            while (true) {
                                ensureActive()
                                val count = input.read(buffer)
                                if (count < 0) break
                                total += count
                                require(total <= 10L * 1024 * 1024) { "Cover exceeds 10 MiB" }
                                output.write(buffer, 0, count)
                            }
                        }
                    }
                    val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    android.graphics.BitmapFactory.decodeFile(temp.path, bounds)
                    require(bounds.outWidth in 1..8192 && bounds.outHeight in 1..8192)
                    check(temp.renameTo(destFile))
                    Uri.fromFile(destFile).toString()
                } finally {
                    temp.delete()
                }
            }.onFailure { if (it is kotlinx.coroutines.CancellationException) throw it }
        }

    suspend fun deleteCover(playlistId: String) = withContext(Dispatchers.IO) {
        val file = getLocalCoverFile(playlistId)
        if (file.exists()) {
            file.delete()
        }
    }
}
