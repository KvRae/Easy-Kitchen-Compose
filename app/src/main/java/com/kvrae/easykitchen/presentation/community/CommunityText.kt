package com.kvrae.easykitchen.presentation.community

import androidx.annotation.StringRes
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.domain.model.AiProblem
import com.kvrae.easykitchen.domain.model.CommunityException
import com.kvrae.easykitchen.domain.model.CommunityProblem
import com.kvrae.easykitchen.domain.model.ReportReason

val Throwable.communityProblem: CommunityProblem get() = (this as? CommunityException)?.problem ?: CommunityProblem.UNAVAILABLE

@get:StringRes
val CommunityProblem.textRes: Int
    get() = when (this) {
        CommunityProblem.SIGNED_OUT -> R.string.community_error_signed_out
        CommunityProblem.EMAIL_UNCONFIRMED -> R.string.community_error_email
        CommunityProblem.LIMIT -> R.string.community_error_limit
        CommunityProblem.INVALID -> R.string.community_error_invalid
        CommunityProblem.PHOTO -> R.string.community_error_photo
        CommunityProblem.NOT_FOUND -> R.string.community_error_not_found
        CommunityProblem.OFFLINE -> R.string.community_error_offline
        CommunityProblem.UNAVAILABLE -> R.string.community_error_unavailable
    }

/** For the button that solves a problem with the account. */
val CommunityProblem.accountProblem: AiProblem?
    get() = when (this) {
        CommunityProblem.SIGNED_OUT -> AiProblem.SIGNED_OUT
        CommunityProblem.EMAIL_UNCONFIRMED -> AiProblem.EMAIL_UNCONFIRMED
        else -> null
    }

@get:StringRes
val ReportReason.labelRes: Int
    get() = when (this) {
        ReportReason.UNSAFE -> R.string.community_report_unsafe
        ReportReason.WRONG -> R.string.community_report_wrong
        ReportReason.PICTURE -> R.string.community_report_picture
        ReportReason.OFFENSIVE -> R.string.community_report_offensive
        ReportReason.COPIED -> R.string.community_report_copied
        ReportReason.REMOVAL -> R.string.community_report_removal
        ReportReason.OTHER -> R.string.community_report_other
    }
