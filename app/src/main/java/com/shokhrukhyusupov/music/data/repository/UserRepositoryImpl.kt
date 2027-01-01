package com.shokhrukhyusupov.music.data.repository

import com.shokhrukhyusupov.music.domain.repository.UserRepository
import kotlinx.coroutines.flow.flowOf
import javax.inject.Inject

class UserRepositoryImpl @Inject constructor() : UserRepository {
    override val currentUser = flowOf(null)
    override val currentAccount = flowOf(null)
}
