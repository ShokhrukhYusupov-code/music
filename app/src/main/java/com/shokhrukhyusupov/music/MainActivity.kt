package com.shokhrukhyusupov.music

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shokhrukhyusupov.music.core.locale.AppLanguageManager
import com.shokhrukhyusupov.music.presentation.root.AppRoot
import com.shokhrukhyusupov.music.presentation.root.RootUiState
import com.shokhrukhyusupov.music.presentation.root.RootViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: RootViewModel by viewModels()

    override fun attachBaseContext(newBase: Context) {
        val savedLanguage = AppLanguageManager.readSavedLanguageSync(newBase)
        super.attachBaseContext(AppLanguageManager.wrapContext(newBase, savedLanguage))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen().setKeepOnScreenCondition {
            viewModel.uiState.value is RootUiState.Loading
        }

        // Базовый edge-to-edge; точный стиль баров задаёт SystemBarsEffect из темы
        enableEdgeToEdge()

        super.onCreate(savedInstanceState)

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            if (state == RootUiState.Failed) {
                androidx.compose.material3.AlertDialog(
                    onDismissRequest = {},
                    text = { androidx.compose.material3.Text(getString(R.string.local_start_failed)) },
                    confirmButton = {
                        androidx.compose.material3.TextButton(onClick = viewModel::retry) {
                            androidx.compose.material3.Text(getString(R.string.library_retry))
                        }
                    },
                )
            }
            (state as? RootUiState.Ready)?.let { AppRoot(it) }
        }
    }
}
