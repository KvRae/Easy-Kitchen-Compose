package com.kvrae.easykitchen.domain.model

enum class CommunityProblem {
    SIGNED_OUT,
    EMAIL_UNCONFIRMED,
    /** Enough recipes or reports for today. */
    LIMIT,
    /** The server refused a field of the recipe. */
    INVALID,
    /** The server can't store photos right now. */
    PHOTO,
    /** The recipe was removed in the meantime. */
    NOT_FOUND,
    OFFLINE,
    UNAVAILABLE,
}

class CommunityException(val problem: CommunityProblem, cause: Throwable? = null) : Exception("Community request failed: $problem", cause)

/** What can be wrong with a recipe. The server knows them by [code]. */
enum class ReportReason(val code: String) {
    UNSAFE("unsafe"),
    WRONG("wrong"),
    PICTURE("picture"),
    OFFENSIVE("offensive"),
    COPIED("copied"),
    /** From someone who is in the photo or whose recipe it is. */
    REMOVAL("removal"),
    OTHER("other"),
}
