package com.kvrae.easykitchen.data.remote.datasource

import com.kvrae.easykitchen.data.remote.dto.ForgetPasswordRequest
import com.kvrae.easykitchen.data.remote.dto.ForgetPasswordResponse
import com.kvrae.easykitchen.data.remote.dto.ResetPasswordRequest
import com.kvrae.easykitchen.data.remote.dto.ResetPasswordResponse
import com.kvrae.easykitchen.data.remote.dto.VerifyOtpResponse
import com.kvrae.easykitchen.domain.exceptions.AuthException
import com.kvrae.easykitchen.domain.exceptions.ServerException
import com.kvrae.easykitchen.utils.FORGET_PASSWORD_URL
import com.kvrae.easykitchen.utils.RESET_PASSWORD_URL
import com.kvrae.easykitchen.utils.VERIFY_OTP_URL
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess

interface ForgetPasswordRemoteDataSource {
    suspend fun forgetPassword(email: String): ForgetPasswordResponse
}

class ForgetPasswordRemoteDataSourceImpl(private val client: HttpClient) : ForgetPasswordRemoteDataSource {
    override suspend fun forgetPassword(email: String): ForgetPasswordResponse =
        client.send(FORGET_PASSWORD_URL, ForgetPasswordRequest(email = email)) { status ->
            when (status) {
                400 -> AuthException.PasswordRecovery.InvalidEmail()
                404 -> AuthException.PasswordRecovery.UserNotFound()
                else -> null
            }
        }
}

interface VerifyOtpRemoteDataSource {
    suspend fun verifyOtp(resetCode: String, token: String): VerifyOtpResponse
}

class VerifyOtpRemoteDataSourceImpl(private val client: HttpClient) : VerifyOtpRemoteDataSource {
    override suspend fun verifyOtp(resetCode: String, token: String): VerifyOtpResponse =
        client.send(VERIFY_OTP_URL, mapOf("resetCode" to resetCode, "token" to token)) { status ->
            when (status) {
                400, 403 -> AuthException.OtpVerification.InvalidCode()
                401 -> AuthException.OtpVerification.ExpiredCode()
                else -> null
            }
        }
}

interface ResetPasswordRemoteDataSource {
    suspend fun resetPassword(email: String, password: String, resetToken: String?): ResetPasswordResponse
}

class ResetPasswordRemoteDataSourceImpl(private val client: HttpClient) : ResetPasswordRemoteDataSource {
    override suspend fun resetPassword(email: String, password: String, resetToken: String?): ResetPasswordResponse =
        client.send(RESET_PASSWORD_URL, ResetPasswordRequest(email, password, resetToken)) { status ->
            when (status) {
                400 -> AuthException.PasswordReset.WeakPassword()
                403 -> AuthException.PasswordReset.VerificationExpired()
                404 -> AuthException.PasswordReset.AccountNotFound()
                else -> null
            }
        }
}

/** [refusal] is what the server means by a status, when the user can do something about it. */
private suspend inline fun <reified T : Any, reified R> HttpClient.send(
    url: String,
    request: T,
    refusal: (status: Int) -> AuthException?,
): R {
    val response = post(url) {
        contentType(ContentType.Application.Json)
        setBody(request)
    }
    if (response.status.isSuccess()) return response.body()
    throw refusal(response.status.value) ?: ServerException(response.status.value)
}
