package com.shokhrukhyusupov.music.core.ui.theme

import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.LocalActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb

/** Непрозрачность подложки: 0.3f = 70% прозрачности. */
private const val SCRIM_ALPHA = 0.25f

/**
 * Применяет стиль системных баров по текущей теме.
 * Вызывать внутри AppTheme { ... }, чтобы MaterialTheme.colorScheme был актуальным.
 */
@Composable
fun SystemBarsEffect() {
    val activity = LocalActivity.current as? ComponentActivity ?: return

    val colorScheme = MaterialTheme.colorScheme
    val scrim = colorScheme.scrim.copy(alpha = SCRIM_ALPHA).toArgb()
    // Тёмная ли тема — определяем по самой схеме, а не по системной настройке
    val isDarkTheme = colorScheme.surface.luminance() < 0.5f

    DisposableEffect(scrim, isDarkTheme) {
        if (isDarkTheme) {
            // Светлые иконки на затемнённой подложке
            activity.enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.dark(scrim),
                navigationBarStyle = SystemBarStyle.dark(scrim),
            )
        } else {
            // Тёмные иконки, подложка прозрачная (чёрная подложка на светлом фоне выглядит грязно)
            activity.enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, scrim),
                navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, scrim),
            )
        }
        onDispose { }
    }
}