package com.shokhrukhyusupov.music.presentation.root

import com.shokhrukhyusupov.music.domain.model.AppSettings

/** Состояние запуска приложения: пока не готово всё нужное — [Loading]. */
sealed interface RootUiState {

    /** Сессия или настройки ещё читаются. На экране держится splash. */
    data object Failed : RootUiState
    data object Loading : RootUiState

    data class Ready(
        val settings: AppSettings,
    ) : RootUiState
}
