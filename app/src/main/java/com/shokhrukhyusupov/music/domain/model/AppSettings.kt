package com.shokhrukhyusupov.music.domain.model

enum class AppTheme {
    SYSTEM,
    LIGHT,
    DARK
}

enum class AppLanguage {
    SYSTEM,
    RUSSIAN,
    ENGLISH,
    UZBEK
}

enum class AudioQuality {
    LOW,
    NORMAL,
    HIGH,
    LOSSLESS
}

data class AppSettings(
    val theme: AppTheme = AppTheme.SYSTEM,
    val language: AppLanguage = AppLanguage.SYSTEM,

    // Playback
    val audioQuality: AudioQuality = AudioQuality.HIGH,
    val crossfadeEnabled: Boolean = false,
    val autoPlayEnabled: Boolean = true,

    // Downloads
    val downloadQuality: AudioQuality = AudioQuality.HIGH,
    val downloadOverWifiOnly: Boolean = false,

    // Notifications
    val pushNotificationsEnabled: Boolean = true,
    val newReleasesNotificationsEnabled: Boolean = true,
    val recommendationsNotificationsEnabled: Boolean = true,
)
