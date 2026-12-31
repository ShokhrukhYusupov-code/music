package com.shokhrukhyusupov.music.presentation.root

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shokhrukhyusupov.music.domain.managers.SessionManager
import com.shokhrukhyusupov.music.domain.managers.SessionState
import com.shokhrukhyusupov.music.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class RootViewModel @Inject constructor(
    sessionManager: SessionManager,
    settingsRepository: SettingsRepository,
) : ViewModel() {

    val uiState: StateFlow<RootUiState> = combine(
        sessionManager.sessionState,
        settingsRepository.settings,
    ) { session, settings ->
        when (session) {
            SessionState.Guest -> RootUiState.Ready(false, settings, guest = true)
            is SessionState.Loading -> RootUiState.Loading
            is SessionState.Authenticated -> RootUiState.Ready(isAuthenticated = true, settings = settings)
            is SessionState.Unauthenticated -> RootUiState.Ready(isAuthenticated = false, settings = settings)
        }
    }.stateIn(
        scope = viewModelScope,
        // Eagerly: splash читает .value до первой подписки из Compose
        started = SharingStarted.Eagerly,
        initialValue = RootUiState.Loading,
    )
}