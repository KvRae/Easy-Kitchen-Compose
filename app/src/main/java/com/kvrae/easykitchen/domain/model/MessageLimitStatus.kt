package com.kvrae.easykitchen.domain.model

sealed class MessageLimitStatus {
    data class Allowed(
        val remaining: Int,
        val maxPerDay: Int
    ) : MessageLimitStatus()

    data class LimitReached(
        val maxPerDay: Int
    ) : MessageLimitStatus()
}

/** AI chef questions per day, shown until the server says how many there really are. */
const val CHEF_MESSAGES_PER_DAY = 5
