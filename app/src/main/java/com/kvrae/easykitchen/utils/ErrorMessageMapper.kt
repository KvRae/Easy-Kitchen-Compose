package com.kvrae.easykitchen.utils

import com.kvrae.easykitchen.R

/**
 * Maps raw error messages from various sources (Gemini API, network, etc.)
 * to user-friendly, translated error messages.
 */
object ErrorMessageMapper {

    fun mapErrorMessage(rawMessage: String?): UiText {
        if (rawMessage.isNullOrBlank()) {
            return UiText.Res(R.string.account_error_request_failed)
        }

        val lowerMessage = rawMessage.lowercase()

        return when {
            // Network/Connection errors
            lowerMessage.contains("timeout") ||
                    lowerMessage.contains("timed out") ->
                UiText.Res(R.string.account_error_timeout)

            lowerMessage.contains("unreachable") ||
                    lowerMessage.contains("offline") ||
                    lowerMessage.contains("socket") ->
                UiText.Res(R.string.account_error_unable_to_connect)

            lowerMessage.contains("connection refused") ||
                    lowerMessage.contains("temporarily unavailable") ->
                UiText.Res(R.string.account_error_service_unavailable)

            lowerMessage.contains("network", ignoreCase = true) ||
                    lowerMessage.contains("connection", ignoreCase = true) ->
                UiText.Res(R.string.account_error_network)

            // Gemini API / AI Chef specific errors
            lowerMessage.contains("api key") ||
                    lowerMessage.contains("unauthorized") ||
                    lowerMessage.contains("authentication failed") ||
                    lowerMessage.contains("not configured") ||
                    lowerMessage.contains("invalid key") ->
                UiText.Res(R.string.account_chat_error_chef_unavailable)

            lowerMessage.contains("quota") ||
                    lowerMessage.contains("rate limit") ||
                    lowerMessage.contains("busy right now") ->
                UiText.Res(R.string.account_chat_error_chef_busy)

            lowerMessage.contains("resource exhausted") ->
                UiText.Res(R.string.account_chat_error_high_demand)

            lowerMessage.contains("invalid argument") ||
                    lowerMessage.contains("malformed") ->
                UiText.Res(R.string.account_chat_error_invalid_request)

            lowerMessage.contains("safety") ||
                    lowerMessage.contains("blocked") ||
                    lowerMessage.contains("couldn't be processed") ->
                UiText.Res(R.string.account_chat_error_not_processed)

            lowerMessage.contains("no response") ||
                    lowerMessage.contains("empty response") ||
                    lowerMessage.contains("couldn't generate a response") ->
                UiText.Res(R.string.account_chat_error_no_response)

            lowerMessage.contains("failed to prepare request body") ||
                    lowerMessage.contains("request body") ->
                UiText.Res(R.string.account_chat_error_send_failed)

            lowerMessage.contains("taking a break") ->
                UiText.Res(R.string.account_chat_error_taking_break)

            lowerMessage.contains("daily limit") ||
                    lowerMessage.contains("limit reached") ->
                UiText.Raw(rawMessage) // Keep limit messages as-is

            // Generic/Unknown errors
            else -> {
                // If message is already user-friendly (doesn't contain technical terms), use it
                val technicalTerms =
                    listOf("exception", "null", "error:", "failed:", "stacktrace", "at ")
                val containsTechnicalTerms = technicalTerms.any { lowerMessage.contains(it) }

                if (!containsTechnicalTerms && rawMessage.length < 100) {
                    UiText.Raw(rawMessage)
                } else {
                    UiText.Res(R.string.account_error_request_failed)
                }
            }
        }
    }
}
