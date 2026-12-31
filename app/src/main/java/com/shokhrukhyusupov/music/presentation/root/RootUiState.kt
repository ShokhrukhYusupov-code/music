package com.shokhrukhyusupov.music.presentation.root

import com.shokhrukhyusupov.music.domain.model.AppSettings

/** Состояние запуска приложения: пока не готово всё нужное — [Loading]. */
sealed interface RootUiState {

    /** Сессия или настройки ещё читаются. На экране держится splash. */
    data object Loading : RootUiState

    data class Ready(
        val isAuthenticated: Boolean,
        val settings: AppSettings,
        val guest: Boolean = false,
    ) : RootUiState
}