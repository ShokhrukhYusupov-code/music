package com.shokhrukhyusupov.music

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shokhrukhyusupov.music.core.locale.AppLanguageManager
import com.shokhrukhyusupov.music.domain.managers.SessionState
import com.shokhrukhyusupov.music.presentation.main.MainViewModel
import com.shokhrukhyusupov.music.core.navigation.AppNavHost
import com.shokhrukhyusupov.music.core.navigation.AppRoute
import com.shokhrukhyusupov.music.presentation.App
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        val savedLanguage = AppLanguageManager.readSavedLanguageSync(newBase)
        super.attachBaseContext(AppLanguageManager.wrapContext(newBase, savedLanguage))
    }
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                lightScrim = Color.Transparent.toArgb(),
                darkScrim = Color.Transparent.toArgb()
            ),
            navigationBarStyle = SystemBarStyle.auto(
                lightScrim = Color.Transparent.toArgb(),
                darkScrim = Color.Transparent.toArgb()
            )
        )

        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        splashScreen.setKeepOnScreenCondition {
            viewModel.sessionState.value is SessionState.Loading
        }

        setContent {
            App {
                val sessionState by viewModel.sessionState.collectAsStateWithLifecycle()

                when (sessionState) {
                    is SessionState.Loading -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }

                    is SessionState.Authenticated,
                    is SessionState.Unauthenticated -> {
                        val startDestination =
                            if (sessionState is SessionState.Authenticated) {
                                AppRoute.Main.Shell
                            } else {
                                AppRoute.Login
                            }

                        key(startDestination) {
                            AppNavHost(startDestination = startDestination)
                        }
                    }
                }
            }
        }
    }
}