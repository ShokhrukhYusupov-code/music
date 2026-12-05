package com.shokhrukhyusupov.music.data.repository

import android.os.Build
import androidx.annotation.RequiresApi
import com.shokhrukhyusupov.music.domain.model.Account
import com.shokhrukhyusupov.music.domain.model.User
import com.shokhrukhyusupov.music.domain.repository.SecureStorage
import com.shokhrukhyusupov.music.domain.repository.UserRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserRepositoryImpl @Inject constructor(
    secureStorage: SecureStorage
) : UserRepository {

    override val currentUser: Flow<User?> = secureStorage.accessTokenFlow
        .map { token ->
            if (token.isNullOrBlank()) {
                null
            } else {
                User(
                    id = "usr_1",
                    username = "shokhrukh",
                    accountId = "acc_1"
                )
            }
        }

    @RequiresApi(Build.VERSION_CODES.O)
    override val currentAccount: Flow<Account?> = secureStorage.accessTokenFlow
        .map { token ->
            if (token.isNullOrBlank()) {
                null
            } else {
                Account(
                    id = "acc_1",
                    name = "Shokhrukh",
                    surname = "Yusupov",
                    dateOfBirth = LocalDate.of(2001, 1, 1),
                    phone = "+998904804480"
                )
            }
        }
}