package com.shokhrukhyusupov.music

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.test.platform.app.InstrumentationRegistry
import com.shokhrukhyusupov.music.data.repository.LibraryFolderStore
import com.shokhrukhyusupov.music.domain.managers.SessionManager
import com.shokhrukhyusupov.music.domain.model.AppSettings
import com.shokhrukhyusupov.music.domain.repository.SecureStorage
import com.shokhrukhyusupov.music.domain.repository.SettingsRepository
import com.shokhrukhyusupov.music.playback.QueueBookmark
import com.shokhrukhyusupov.music.playback.QueueResumeStore
import com.shokhrukhyusupov.music.presentation.root.RootUiState
import com.shokhrukhyusupov.music.presentation.root.RootViewModel
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.io.IOException

class RecoveryTest {
    private class Owner(val id: String) : SecureStorage {
        override suspend fun initialize() = Unit
        override suspend fun getUserId() = id
    }

    @Test fun startupFailureAllowsRetry() = runBlocking {
        var attempts = 0
        val settings = object : SettingsRepository {
            override val settings = flow {
                if (++attempts == 1) throw IOException("read")
                emit(AppSettings())
            }
            override suspend fun updateSettings(update: (AppSettings) -> AppSettings) = Unit
        }
        val model = withContext(Dispatchers.Main) { RootViewModel(SessionManager(Owner("qa")), settings) }
        withTimeout(5000) { model.uiState.first { it == RootUiState.Failed } }
        withContext(Dispatchers.Main) { model.retry() }
        withTimeout(5000) { model.uiState.first { it is RootUiState.Ready } }
        assertEquals(2, attempts)
    }

    @Test fun failedReorderKeepsPreviousCommitInBothSections() = runBlocking {
        val preferences = object : DataStore<Preferences> {
            override val data = MutableStateFlow(emptyPreferences())
            var writes = 0
            override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
                if (++writes % 2 == 0) throw IOException("write")
                return transform(data.value).also { data.value = it }
            }
        }
        val owner = Owner("qa")
        val library = LibraryFolderStore(preferences, owner)
        for ((i, store) in listOf(library, library.forHome()).withIndex()) {
            val first = listOf("first-$i", "second")
            store.persistOrder(first, emptyList()) { fail() }
            var restored: List<String>? = null
            store.persistOrder(first.reversed(), emptyList()) { restored = it }
            assertEquals(first, restored)
        }
        val reopened = LibraryFolderStore(preferences, owner)
        assertEquals("first-0", reopened.readOrder().first())
        assertEquals("first-1", reopened.forHome().readOrder().first())
    }

    @Test fun queueSurvivesStoreRecreationAndIsScoped() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val owner = Owner("qa-${System.nanoTime()}")
        val target = File(context.noBackupFilesDir, "queue-${owner.id}.json")
        try {
            val bookmark = QueueBookmark(listOf("one", "two", "one"), 2, 4321, 2, listOf(1, 0, 2))
            val writer = QueueResumeStore(context, owner)
            writer.save(bookmark)
            withTimeout(5000) { while (writer.load() == null) delay(10) }
            assertEquals(bookmark, QueueResumeStore(context, owner).load())
            assertNull(QueueResumeStore(context, Owner(owner.id + "-other")).load())
        } finally {
            target.delete()
        }
        Unit
    }
}
