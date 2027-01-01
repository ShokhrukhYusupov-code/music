package com.shokhrukhyusupov.music.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.shokhrukhyusupov.music.domain.model.LibraryFolder
import com.shokhrukhyusupov.music.domain.repository.SecureStorage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import com.shokhrukhyusupov.music.domain.model.withFolder
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject

class LibraryFolderStore private constructor(
    private val scope: String,
    private val preferences: DataStore<Preferences>,
    private val session: SecureStorage,
) {
    @Inject constructor(preferences: DataStore<Preferences>, session: SecureStorage) :
        this("library", preferences, session)

    private val orderLock = Mutex()

    suspend fun change(folder: LibraryFolder, delete: Boolean) = update { current ->
        if (delete) current.filterNot { it.id == folder.id } else current.withFolder(folder)
    }

    suspend fun persistOrder(order: List<String>, previous: List<String>, failed: (List<String>) -> Unit) {
        orderLock.withLock {
            try {
                saveOrder(order)
            } catch (_: java.io.IOException) {
                val saved = try { readOrder() } catch (_: java.io.IOException) { previous }
                failed(saved)
            }
        }
    }

    fun forHome() = LibraryFolderStore("home", preferences, session)

    private suspend fun key() = stringPreferencesKey("${scope}_tabs_${session.getUserId()}")

    private suspend fun orderKey() =
        stringPreferencesKey("${scope}_tab_order_${session.getUserId()}")

    suspend fun readOrder(): List<String> =
        CatalogJson.order(preferences.data.first()[orderKey()])

    suspend fun saveOrder(order: List<String>) {
        val key = orderKey()
        preferences.edit { it[key] = Json.encodeToString(order) }
    }

    suspend fun read(): List<LibraryFolder> =
        CatalogJson.folders(preferences.data.first()[key()])

    suspend fun update(change: (List<LibraryFolder>) -> List<LibraryFolder>): List<LibraryFolder> {
        val key = key()
        val result = preferences.edit { data ->
            data[key] = Json.encodeToString(change(CatalogJson.folders(data[key])))
        }
        return Json.decodeFromString(checkNotNull(result[key]))
    }
}
