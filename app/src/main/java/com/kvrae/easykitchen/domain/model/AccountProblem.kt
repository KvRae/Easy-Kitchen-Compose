package com.kvrae.easykitchen.domain.model

/** Why creating an account or confirming an email failed. */
enum class AccountProblem {
    /** The username or email belongs to another account. */
    ACCOUNT_EXISTS,
    INVALID_DETAILS,
    WRONG_CODE,
    /** Too old, or tried too often. */
    EXPIRED_CODE,
    TOO_MANY_CODES,
    EMAIL_FAILED,
    ALREADY_CONFIRMED,
    SIGNED_OUT,
    UNAVAILABLE,
    OFFLINE,
}

class AccountException(val problem: AccountProblem, cause: Throwable? = null) :
    Exception("Account request failed: $problem", cause)
