package com.shokhrukhyusupov.music.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.shokhrukhyusupov.music.domain.model.LibraryFolder
import com.shokhrukhyusupov.music.domain.repository.SecureStorage
import kotlinx.coroutines.flow.first
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject

class LibraryFolderStore @Inject constructor(
    private val preferences: DataStore<Preferences>,
    private val session: SecureStorage,
) {
    private suspend fun key() = stringPreferencesKey("library_tabs_${checkNotNull(session.getUserId())}")

    private suspend fun orderKey() =
        stringPreferencesKey("library_tab_order_${checkNotNull(session.getUserId())}")

    suspend fun readOrder(): List<String> =
        Json.decodeFromString(preferences.data.first()[orderKey()] ?: "[]")

    suspend fun saveOrder(order: List<String>) {
        val key = orderKey()
        preferences.edit { it[key] = Json.encodeToString(order) }
    }

    suspend fun read(): List<LibraryFolder> =
        Json.decodeFromString(preferences.data.first()[key()] ?: "[]")

    suspend fun update(change: (List<LibraryFolder>) -> List<LibraryFolder>): List<LibraryFolder> {
        val key = key()
        val result = preferences.edit { data ->
            data[key] = Json.encodeToString(change(Json.decodeFromString(data[key] ?: "[]")))
        }
        return Json.decodeFromString(checkNotNull(result[key]))
    }
}
