package com.shokhrukhyusupov.music

import android.net.Uri
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.platform.app.InstrumentationRegistry
import com.shokhrukhyusupov.music.core.ui.component.FilterRow
import com.shokhrukhyusupov.music.core.ui.theme.AppTheme
import com.shokhrukhyusupov.music.data.datasource.local.DataStoreSettingsDataSource
import com.shokhrukhyusupov.music.data.storage.CoverStorageManager
import com.shokhrukhyusupov.music.domain.model.AppLanguage
import com.shokhrukhyusupov.music.presentation.library.component.CreatePlaylistDialog
import com.shokhrukhyusupov.music.presentation.settings.SettingsScreen
import com.shokhrukhyusupov.music.presentation.settings.SettingsUiState
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File

class AcceptanceTest {
    @get:Rule val compose = createComposeRule()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test fun localSettingsOpenWithoutAccount() {
        compose.setContent {
            AppTheme { SettingsScreen(SettingsUiState(isSettingsLoading = false), {}, {}) }
        }
        compose.onNodeWithText(context.getString(R.string.settings_screen_title)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.settings_theme_title)).performClick()
        compose.onNodeWithText(context.getString(R.string.settings_theme_dark)).assertIsDisplayed()
    }

    @Test fun draftRestoresAndBusyButtonRejectsRepeat() {
        val restore = StateRestorationTester(compose)
        val saving = mutableStateOf(false)
        val submissions = mutableListOf<String>()
        restore.setContent {
            AppTheme {
                CreatePlaylistDialog({}, saving.value, false, {}) { title, description, _ ->
                    submissions.add("$title/$description")
                    saving.value = true
                }
            }
        }
        val fields = compose.onAllNodes(hasSetTextAction())
        fields[0].performTextInput("Draft")
        fields[1].performTextInput("Details")
        restore.emulateSavedInstanceStateRestore()
        val submit = compose.onNode(hasText(context.getString(R.string.create_playlist)) and hasClickAction())
        submit.performClick()
        submit.assertIsNotEnabled()
        assertEquals(listOf("Draft/Details"), submissions)
    }

    @Test fun filtersExposeMoveAndResetWithoutDrag() {
        val ids = mutableStateOf(listOf("Alpha", "Beta"))
        val selected = mutableStateOf(listOf("Alpha"))
        compose.setContent {
            AppTheme {
                FilterRow(ids.value, selected.value, { selected.value = it }, { it }, {},
                    R.string.folder_new, false, {}, { ids.value = it })
            }
        }
        val alpha = compose.onNodeWithText("Alpha").assertIsSelected()
        val action = alpha.fetchSemanticsNode().config[SemanticsActions.CustomActions]
            .single { it.label == context.getString(R.string.move_later) }
        compose.runOnIdle { assertTrue(action.action()) }
        compose.runOnIdle { assertEquals(listOf("Beta", "Alpha"), ids.value) }
        compose.onNodeWithContentDescription(context.getString(R.string.clear_filter)).performClick()
        compose.runOnIdle { assertTrue(selected.value.isEmpty()) }
    }
}

class StorageAcceptanceTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test fun offlineSettingsRoundTrip() = runBlocking {
        val file = File(context.cacheDir, "language-${System.nanoTime()}.preferences_pb")
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val preferences = PreferenceDataStoreFactory.create(scope = scope) { file }
            val source = DataStoreSettingsDataSource(preferences)
            for (language in listOf(AppLanguage.ENGLISH, AppLanguage.RUSSIAN, AppLanguage.UZBEK, AppLanguage.ENGLISH)) {
                source.updateSettings { it.copy(language = language) }
                assertEquals(language, source.settings.first().language)
            }
        } finally {
            scope.coroutineContext.job.cancelAndJoin()
            file.delete()
        }
    }

    @Test fun unavailableCoverDoesNotOverwritePreviousFile() = runBlocking {
        val storage = CoverStorageManager(context)
        val id = "qa-${System.nanoTime()}"
        val target = storage.getLocalCoverFile(id)
        try {
            target.writeText("previous")
            for (uri in listOf("https://invalid.example/cover", "content://qa.invalid/missing")) {
                assertTrue(storage.copyFromUri(id, Uri.parse(uri)).isFailure)
                assertEquals("previous", target.readText())
            }
        } finally {
            storage.deleteCover(id)
        }
    }
}
