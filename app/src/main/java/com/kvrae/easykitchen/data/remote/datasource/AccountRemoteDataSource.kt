package com.kvrae.easykitchen.data.remote.datasource

import android.util.Log
import com.kvrae.easykitchen.data.remote.dto.AccountErrorResponse
import com.kvrae.easykitchen.data.remote.dto.CodeSentResponse
import com.kvrae.easykitchen.data.remote.dto.ConfirmCodeRequest
import com.kvrae.easykitchen.data.remote.dto.LoginResponse
import com.kvrae.easykitchen.data.remote.dto.RegisterRequest
import com.kvrae.easykitchen.data.session.SessionManager
import com.kvrae.easykitchen.data.session.SignedOutException
import com.kvrae.easykitchen.domain.model.AccountException
import com.kvrae.easykitchen.domain.model.AccountProblem
import com.kvrae.easykitchen.utils.CONFIRM_EMAIL_URL
import com.kvrae.easykitchen.utils.CONFIRM_SIGN_UP_URL
import com.kvrae.easykitchen.utils.EMAIL_CODE_URL
import com.kvrae.easykitchen.utils.SIGN_UP_URL
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import java.io.IOException
import kotlinx.coroutines.CancellationException

/** Creating an account and confirming its email. Failures are [AccountException]s. */
interface AccountRemoteDataSource {
    /** Emails a code. The account doesn't exist until [confirmSignUp]. */
    suspend fun signUp(request: RegisterRequest): CodeSentResponse
    suspend fun confirmSignUp(request: ConfirmCodeRequest): LoginResponse

    /** For an account made before emails were confirmed. */
    suspend fun sendEmailCode(): CodeSentResponse
    suspend fun confirmEmail(request: ConfirmCodeRequest)
}

class AccountRemoteDataSourceImpl(
    private val client: HttpClient,
    private val session: SessionManager,
) : AccountRemoteDataSource {

    override suspend fun signUp(request: RegisterRequest): CodeSentResponse =
        checked { post(SIGN_UP_URL, request).orThrow().body() }

    override suspend fun confirmSignUp(request: ConfirmCodeRequest): LoginResponse =
        checked { post(CONFIRM_SIGN_UP_URL, request).orThrow().body() }

    override suspend fun sendEmailCode(): CodeSentResponse =
        checked { session.authorized { client.post(EMAIL_CODE_URL) { bearerAuth(it) } }.orThrow().body() }

    override suspend fun confirmEmail(request: ConfirmCodeRequest) {
        checked { session.authorized { post(CONFIRM_EMAIL_URL, request, it) }.orThrow() }
    }

    private suspend inline fun <reified T : Any> post(url: String, request: T, token: String? = null): HttpResponse =
        client.post(url) {
            token?.let { bearerAuth(it) }
            contentType(ContentType.Application.Json)
            setBody(request)
        }

    private suspend fun HttpResponse.orThrow(): HttpResponse {
        if (status.isSuccess()) return this
        val code = body<AccountErrorResponse>().code
        Log.w("AccountRemoteDataSource", "Account request answered ${status.value} $code")
        throw AccountException(
            when (code) {
                "account_exists" -> AccountProblem.ACCOUNT_EXISTS
                "invalid" -> AccountProblem.INVALID_DETAILS
                "wrong_code" -> AccountProblem.WRONG_CODE
                "expired" -> AccountProblem.EXPIRED_CODE
                "too_many" -> AccountProblem.TOO_MANY_CODES
                "email_failed" -> AccountProblem.EMAIL_FAILED
                "already_verified" -> AccountProblem.ALREADY_CONFIRMED
                else -> AccountProblem.UNAVAILABLE
            }
        )
    }

    private suspend fun <T> checked(request: suspend () -> T): T = try {
        request()
    } catch (e: CancellationException) {
        throw e
    } catch (e: AccountException) {
        throw e
    } catch (e: SignedOutException) {
        throw AccountException(AccountProblem.SIGNED_OUT, e)
    } catch (e: IOException) {
        throw AccountException(AccountProblem.OFFLINE, e)
    } catch (e: Exception) {
        // For example a web page from a proxy while the server restarts
        throw AccountException(AccountProblem.UNAVAILABLE, e)
    }
}
