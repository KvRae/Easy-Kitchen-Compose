package com.kvrae.easykitchen.domain.exceptions

/** The server answered with an error. [serverMessage] is for the log only, never for the screen. */
class ServerException(val status: Int, serverMessage: String? = null) : Exception("Server answered $status $serverMessage")
