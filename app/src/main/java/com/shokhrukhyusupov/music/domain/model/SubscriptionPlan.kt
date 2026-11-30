package com.shokhrukhyusupov.music.domain.model

data class SubscriptionPlan(
    val id: String,
    val title: String,
    val price: String,
    val durationMonths: Int
)