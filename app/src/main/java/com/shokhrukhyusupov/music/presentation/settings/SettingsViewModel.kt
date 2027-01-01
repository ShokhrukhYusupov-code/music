package com.shokhrukhyusupov.music.presentation.settings

import com.shokhrukhyusupov.music.R
import com.shokhrukhyusupov.music.domain.model.AppSettings
import com.shokhrukhyusupov.music.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val strings: com.shokhrukhyusupov.music.core.locale.LocalStrings,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        SettingsUiState()
    )

    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        observeSettings()
    }

    private fun observeSettings() {
        viewModelScope.launch {
            settingsRepository.settings
                .catch { exception ->
                    _uiState.update {
                        it.copy(
                            isSettingsLoading = false,
                            error = strings[R.string.settings_load_failed]
                        )
                    }
                }
                .collect { settings ->
                    _uiState.update {
                        it.copy(
                            settings = settings,
                            isSettingsLoading = false
                        )
                    }
                }
        }
    }

    fun updateSettings(
        update: (AppSettings) -> AppSettings
    ) {
        viewModelScope.launch {
            try {
                settingsRepository.updateSettings(update)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        error = strings[R.string.folder_error]
                    )
                }
            }
        }
    }

}
