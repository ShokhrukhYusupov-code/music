package com.shokhrukhyusupov.music.presentation.root

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shokhrukhyusupov.music.domain.managers.SessionManager
import kotlinx.coroutines.launch
import com.shokhrukhyusupov.music.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.MutableStateFlow
import javax.inject.Inject

@HiltViewModel
class RootViewModel @Inject constructor(
    private val sessionManager: SessionManager,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val state = MutableStateFlow<RootUiState>(RootUiState.Loading)
    val uiState: StateFlow<RootUiState> = state

    init { start() }

    fun retry() {
        if (state.compareAndSet(RootUiState.Failed, RootUiState.Loading)) start()
    }

    private fun start() {
        viewModelScope.launch {
            try {
                sessionManager.initialize()
                settingsRepository.settings.collect {
                    state.value = RootUiState.Ready(it)
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                state.value = RootUiState.Failed
            }
        }
    }
}
