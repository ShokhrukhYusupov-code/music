package com.shokhrukhyusupov.music

import com.shokhrukhyusupov.music.domain.repository.AuthRepository
import com.shokhrukhyusupov.music.presentation.auth.login.LoginViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LoginViewModelTest {
    private val model = LoginViewModel(object : AuthRepository {
        override suspend fun login(phone: String, password: String): Result<Unit> = error("Unexpected login")
        override suspend fun register(phone: String, password: String): Result<Unit> = error("Unexpected register")
        override suspend fun guest() = error("Unexpected guest")
        override suspend fun logout() = error("Unexpected logout")
    })

    @Test
    fun editingPhoneClearsOnlyPhoneError() {
        model.login()
        assertEquals(R.string.error_phone_required, model.uiState.value.phoneError)
        model.onPhoneChanged("+998901234567")
        assertNull(model.uiState.value.phoneError)
        assertEquals(R.string.error_password_required, model.uiState.value.passwordError)
    }

    @Test
    fun correctingShortPasswordClearsItsError() {
        model.onPasswordChanged("12")
        model.login()
        assertEquals(R.string.error_password_short, model.uiState.value.passwordError)
        model.onPasswordChanged("123456")
        assertNull(model.uiState.value.passwordError)
        assertEquals(R.string.error_phone_required, model.uiState.value.phoneError)
    }
}
