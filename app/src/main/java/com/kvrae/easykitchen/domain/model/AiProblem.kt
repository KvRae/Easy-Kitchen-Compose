package com.kvrae.easykitchen.domain.model

/** Why an AI request failed. */
enum class AiProblem {
    /** This device or account has used its requests for today. */
    DEVICE_LIMIT,
    /** Nobody is signed in. */
    SIGNED_OUT,
    /** The account's email isn't confirmed. */
    EMAIL_UNCONFIRMED,
    /** Everyone together, or everyone on this network, has used the requests for today. */
    SHARED_LIMIT,
    BUSY,
    /** The AI refused the question or photo. */
    BLOCKED,
    UNAVAILABLE,
    OFFLINE,
}

class AiException(
    val problem: AiProblem,
    /** What the server said is left today, when it said so. */
    val quota: AiQuota? = null,
    cause: Throwable? = null,
) : Exception("AI request failed: $problem", cause)

/** Requests of one kind (questions or scans) left today. */
data class AiQuota(val remaining: Int, val limit: Int)
