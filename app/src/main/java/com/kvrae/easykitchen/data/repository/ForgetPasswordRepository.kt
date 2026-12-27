package com.kvrae.easykitchen.data.repository

import kotlinx.coroutines.CancellationException
import com.kvrae.easykitchen.data.remote.datasource.ForgetPasswordRemoteDataSource
import com.kvrae.easykitchen.data.remote.datasource.ResetPasswordRemoteDataSource
import com.kvrae.easykitchen.data.remote.datasource.VerifyOtpRemoteDataSource
import com.kvrae.easykitchen.data.remote.dto.ForgetPasswordResponse
import com.kvrae.easykitchen.data.remote.dto.ResetPasswordResponse
import com.kvrae.easykitchen.data.remote.dto.VerifyOtpResponse

interface ForgetPasswordRepository {
    suspend fun forgetPassword(email: String): Result<ForgetPasswordResponse>
    suspend fun verifyOtp(resetCode: String, token: String): Result<VerifyOtpResponse>
    suspend fun resetPassword(
        email: String,
        password: String,
        resetToken: String?
    ): Result<ResetPasswordResponse>
}

class ForgetPasswordRepositoryImpl(
    private val forgetPasswordRemoteDataSource: ForgetPasswordRemoteDataSource,
    private val verifyOtpRemoteDataSource: VerifyOtpRemoteDataSource,
    private val resetPasswordRemoteDataSource: ResetPasswordRemoteDataSource
) : ForgetPasswordRepository {

    override suspend fun forgetPassword(email: String): Result<ForgetPasswordResponse> =
        result { forgetPasswordRemoteDataSource.forgetPassword(email) }

    override suspend fun verifyOtp(resetCode: String, token: String): Result<VerifyOtpResponse> =
        result { verifyOtpRemoteDataSource.verifyOtp(resetCode, token) }

    override suspend fun resetPassword(
        email: String,
        password: String,
        resetToken: String?
    ): Result<ResetPasswordResponse> = result { resetPasswordRemoteDataSource.resetPassword(email, password, resetToken) }

    private suspend fun <T> result(request: suspend () -> T): Result<T> = try {
        Result.success(request())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
