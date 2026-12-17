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

/** AI chef questions per day, shared by the Chef tab and cook mode. */
const val CHEF_MESSAGES_PER_DAY = 5
