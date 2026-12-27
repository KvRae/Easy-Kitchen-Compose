package com.kvrae.easykitchen.data.repository

import com.kvrae.easykitchen.data.remote.datasource.AccountRemoteDataSource
import com.kvrae.easykitchen.data.remote.dto.CodeSentResponse
import com.kvrae.easykitchen.data.remote.dto.ConfirmCodeRequest
import com.kvrae.easykitchen.data.remote.dto.LoginResponse
import com.kvrae.easykitchen.data.remote.dto.RegisterRequest
import kotlinx.coroutines.CancellationException

/** Keeps the account signed in on this phone. */
fun interface SignedInUserStore {
    /** [remember]: also after the app is closed. */
    suspend fun save(response: LoginResponse, remember: Boolean)
}

/** Failures are [com.kvrae.easykitchen.domain.model.AccountException]s. */
interface AccountRepository {
    suspend fun signUp(username: String, email: String, password: String): Result<CodeSentResponse>

    /** Creates the account and signs in. */
    suspend fun confirmSignUp(token: String, code: String): Result<Unit>
    suspend fun sendEmailCode(): Result<CodeSentResponse>
    suspend fun confirmEmail(token: String, code: String): Result<Unit>
}

class AccountRepositoryImpl(
    private val remote: AccountRemoteDataSource,
    private val signedInUser: SignedInUserStore,
) : AccountRepository {
    override suspend fun signUp(username: String, email: String, password: String) =
        result { remote.signUp(RegisterRequest(username, email, password)) }

    override suspend fun confirmSignUp(token: String, code: String) =
        result { signedInUser.save(remote.confirmSignUp(ConfirmCodeRequest(token, code)), remember = true) }

    override suspend fun sendEmailCode() = result { remote.sendEmailCode() }

    override suspend fun confirmEmail(token: String, code: String) =
        result { remote.confirmEmail(ConfirmCodeRequest(token, code)) }

    private suspend fun <T> result(request: suspend () -> T): Result<T> = try {
        Result.success(request())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
