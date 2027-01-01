package com.shokhrukhyusupov.music.presentation.root

import androidx.compose.runtime.Composable
import com.shokhrukhyusupov.music.core.navigation.AppNavHost
import com.shokhrukhyusupov.music.core.navigation.AppRoute
import com.shokhrukhyusupov.music.core.ui.theme.AppTheme
import com.shokhrukhyusupov.music.core.ui.theme.SystemBarsEffect

@Composable
fun AppRoot(state: RootUiState.Ready) {
    AppTheme(appTheme = state.settings.theme) {
        SystemBarsEffect()
        AppNavHost(startDestination = AppRoute.Main.Shell)
    }
}
