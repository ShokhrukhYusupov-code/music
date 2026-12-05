package com.shokhrukhyusupov.music.domain.repository

import com.shokhrukhyusupov.music.domain.model.Account
import com.shokhrukhyusupov.music.domain.model.User
import kotlinx.coroutines.flow.Flow

interface UserRepository {
    val currentUser: Flow<User?>
    val currentAccount: Flow<Account?>
}