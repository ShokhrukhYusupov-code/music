package com.shokhrukhyusupov.music.data.storage

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.shokhrukhyusupov.music.domain.repository.SecureStorage
import dagger.hilt.android.qualifiers.ApplicationContext
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import kotlinx.coroutines.flow.first
import androidx.datastore.preferences.core.emptyPreferences
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "secure_tokens",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

@Singleton
class SecureStorageImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : SecureStorage {

    private val owner = stringPreferencesKey("user_id")

    override suspend fun initialize() {
        context.dataStore.edit { data ->
            // Preserve the active local library without retaining demo credentials.
            val id = data[owner]?.takeIf { it == "usr_1" } ?: "guest"
            data.clear()
            data[owner] = id
        }
    }

    override suspend fun getUserId(): String = context.dataStore.data.first()[owner] ?: "guest"
}
