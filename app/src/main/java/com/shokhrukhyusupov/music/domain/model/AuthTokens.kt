package com.shokhrukhyusupov.music.domain.model

data class AuthTokens(
    val accessToken: String,
    val refreshToken: String
)