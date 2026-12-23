package com.kvrae.easykitchen.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class RefreshRequest(val refreshToken: String)

@Serializable
data class RefreshResponse(val token: String, val refreshToken: String, val expiresIn: Long)

/** A code was emailed to [email]. [token] goes back to the server with it. */
@Serializable
data class CodeSentResponse(val email: String, val token: String)

@Serializable
data class ConfirmCodeRequest(val token: String, val code: String)

@Serializable
data class AccountErrorResponse(val code: String? = null)
