package com.shokhrukhyusupov.music.core.locale

import android.content.Context
import androidx.annotation.StringRes
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class LocalStrings @Inject constructor(@ApplicationContext private val context: Context) {
    operator fun get(@StringRes id: Int): String =
        AppLanguageManager.wrapContext(context, AppLanguageManager.readSavedLanguageSync(context)).getString(id)
}
