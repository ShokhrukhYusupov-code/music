package com.shokhrukhyusupov.music.presentation.root

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import com.shokhrukhyusupov.music.core.navigation.AppNavHost
import com.shokhrukhyusupov.music.core.navigation.AppRoute
import com.shokhrukhyusupov.music.core.ui.theme.AppTheme
import com.shokhrukhyusupov.music.core.ui.theme.SystemBarsEffect

/**
 * Корень UI: тема + системные бары + навигация. Без ViewModel — всё берётся из [state],
 * поэтому легко открыть в @Preview с любым RootUiState.Ready.
 */
val LocalGuest = androidx.compose.runtime.staticCompositionLocalOf { false }

@Composable
fun AppRoot(state: RootUiState.Ready) {
    val startDestination = if (state.isAuthenticated || state.guest) AppRoute.Main.Shell else AppRoute.Login

    AppTheme(appTheme = state.settings.theme) {
        SystemBarsEffect()

        // key пересоздаёт NavHost при смене сессии (логин / логаут)
        key(startDestination) {
            androidx.compose.runtime.CompositionLocalProvider(LocalGuest provides state.guest) {
                AppNavHost(startDestination = startDestination)
            }
        }
    }
}