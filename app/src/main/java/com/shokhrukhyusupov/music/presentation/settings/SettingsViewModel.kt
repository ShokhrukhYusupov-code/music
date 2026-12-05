package com.shokhrukhyusupov.music.presentation.settings

import android.content.Context
import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shokhrukhyusupov.music.domain.model.AppSettings
import com.shokhrukhyusupov.music.domain.repository.AuthRepository
import com.shokhrukhyusupov.music.domain.repository.SettingsRepository
import com.shokhrukhyusupov.music.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
    private val settingsRepository: SettingsRepository,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        SettingsUiState(
            appVersion = getAppVersion()
        )
    )

    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        observeSettings()
        observeUser()
    }

    private fun observeSettings() {
        viewModelScope.launch {
            settingsRepository.settings
                .catch { exception ->
                    _uiState.update {
                        it.copy(
                            isSettingsLoading = false,
                            error = exception.localizedMessage
                                ?: "Не удалось загрузить настройки"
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

    private fun observeUser() {
        viewModelScope.launch {
            combine(
                userRepository.currentUser,
                userRepository.currentAccount
            ) { user, account ->
                user to account
            }.collect { (user, account) ->
                _uiState.update {
                    it.copy(
                        user = user,
                        account = account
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
                        error = e.localizedMessage
                            ?: "Не удалось сохранить настройки"
                    )
                }
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    error = null
                )
            }

            try {
                authRepository.logout()

                _uiState.update {
                    it.copy(isLoading = false)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = e.localizedMessage
                            ?: "Не удалось выйти из аккаунта"
                    )
                }
            }
        }
    }

    private fun getAppVersion(): String {
        return try {
            val packageManager = context.packageManager
            val packageName = context.packageName

            val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getPackageInfo(
                    packageName,
                    android.content.pm.PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                packageManager.getPackageInfo(packageName, 0)
            }

            val versionName = packageInfo.versionName ?: "1.0.4"

            val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                packageInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                packageInfo.versionCode.toLong()
            }

            "v$versionName (Build $versionCode)"

        } catch (_: Exception) {
            "v1.0.4 (Build 140)"
        }
    }
}
