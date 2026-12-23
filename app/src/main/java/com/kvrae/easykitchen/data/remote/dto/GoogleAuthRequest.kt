package com.kvrae.easykitchen.data.remote.dto

import kotlinx.serialization.Serializable

/** Only the signed token: the server reads the name and email from it after checking it with Google. */
@Serializable
data class GoogleAuthRequest(val idToken: String)
