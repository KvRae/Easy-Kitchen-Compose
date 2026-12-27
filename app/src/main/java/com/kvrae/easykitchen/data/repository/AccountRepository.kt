package com.kvrae.easykitchen.data.repository

import com.kvrae.easykitchen.domain.model.AccountProblem
import com.kvrae.easykitchen.domain.model.AccountException
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.Flow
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
    /** Each time the account's email turns out to be confirmed, for what was waiting for it. */
    val emailConfirmed: Flow<Unit>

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
    private val _emailConfirmed = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    override val emailConfirmed: Flow<Unit> = _emailConfirmed.asSharedFlow()

    override suspend fun signUp(username: String, email: String, password: String) =
        result { remote.signUp(RegisterRequest(username, email, password)) }

    override suspend fun confirmSignUp(token: String, code: String) =
        result { signedInUser.save(remote.confirmSignUp(ConfirmCodeRequest(token, code)), remember = true) }

    override suspend fun sendEmailCode() = result { remote.sendEmailCode() }.onFailure {
        if ((it as? AccountException)?.problem == AccountProblem.ALREADY_CONFIRMED) _emailConfirmed.tryEmit(Unit)
    }

    override suspend fun confirmEmail(token: String, code: String) =
        result { remote.confirmEmail(ConfirmCodeRequest(token, code)) }.onSuccess { _emailConfirmed.tryEmit(Unit) }

    private suspend fun <T> result(request: suspend () -> T): Result<T> = try {
        Result.success(request())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
