package com.shokhrukhyusupov.music.domain.repository

import com.shokhrukhyusupov.music.domain.model.Account

interface AccountRepository {
    suspend fun getAccount(): Result<Account>
    suspend fun updateAccount(account: Account): Result<Unit>
}