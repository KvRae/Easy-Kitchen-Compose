package com.kvrae.easykitchen.utils

import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.domain.model.AiException
import com.kvrae.easykitchen.domain.model.AiProblem

/** The translated message for a failed AI request. [limitReached] is the plural for a used up daily limit. */
fun aiErrorText(error: Throwable, limitReached: Int): UiText {
    val ai = error as? AiException ?: return UiText.Res(R.string.ai_error_unavailable)
    return when (ai.problem) {
        AiProblem.DEVICE_LIMIT -> ai.quota?.let { UiText.Plural(limitReached, it.limit) }
            ?: UiText.Res(R.string.ai_error_shared_limit)
        AiProblem.SHARED_LIMIT -> UiText.Res(R.string.ai_error_shared_limit)
        AiProblem.SIGNED_OUT -> UiText.Res(R.string.ai_error_signed_out)
        AiProblem.EMAIL_UNCONFIRMED -> UiText.Res(R.string.ai_error_email_unconfirmed)
        AiProblem.BUSY -> UiText.Res(R.string.ai_error_busy)
        AiProblem.BLOCKED -> UiText.Res(R.string.ai_error_blocked)
        AiProblem.UNAVAILABLE -> UiText.Res(R.string.ai_error_unavailable)
        AiProblem.OFFLINE -> UiText.Res(R.string.ai_error_offline)
    }
}
