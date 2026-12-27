package com.kvrae.easykitchen.data.remote.datasource

import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import io.ktor.client.request.header
import android.util.Log
import com.kvrae.easykitchen.data.remote.dto.CommunityErrorResponse
import com.kvrae.easykitchen.data.remote.dto.MySharedRecipes
import com.kvrae.easykitchen.data.remote.dto.ReportRequest
import com.kvrae.easykitchen.data.remote.dto.ShareRecipeRequest
import com.kvrae.easykitchen.data.session.SessionManager
import com.kvrae.easykitchen.data.session.SignedOutException
import com.kvrae.easykitchen.domain.model.CommunityException
import com.kvrae.easykitchen.domain.model.CommunityProblem
import com.kvrae.easykitchen.utils.COMMUNITY_RECIPES_URL
import com.kvrae.easykitchen.utils.COMMUNITY_REPORTS_URL
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import java.io.IOException
import kotlinx.coroutines.CancellationException

/** Recipes shared by users, and reports. Failures are [CommunityException]s. */
interface CommunityRemoteDataSource {
    /** [photo] is a JPEG of the dish. */
    suspend fun share(recipe: ShareRecipeRequest, photo: ByteArray? = null)
    suspend fun mine(): MySharedRecipes
    suspend fun remove(id: String)
    suspend fun report(report: ReportRequest)
}

class CommunityRemoteDataSourceImpl(
    private val client: HttpClient,
    private val device: DeviceIdProvider,
    private val session: SessionManager,
) : CommunityRemoteDataSource {

    override suspend fun share(recipe: ShareRecipeRequest, photo: ByteArray?) {
        request { token ->
            client.post(COMMUNITY_RECIPES_URL) {
                bearerAuth(token)
                if (photo == null) {
                    contentType(ContentType.Application.Json)
                    setBody(recipe)
                } else {
                    setBody(MultiPartFormDataContent(formData {
                        append("recipe", Json.encodeToString(recipe))
                        append("photo", photo, Headers.build {
                            append(HttpHeaders.ContentType, ContentType.Image.JPEG.toString())
                            append(HttpHeaders.ContentDisposition, "filename=\"photo.jpg\"")
                        })
                    }))
                }
            }
        }
    }

    override suspend fun mine(): MySharedRecipes =
        try {
            request { client.get("$COMMUNITY_RECIPES_URL/mine") { bearerAuth(it) } }.body()
        } catch (e: CancellationException) {
            throw e
        } catch (e: CommunityException) {
            throw e
        } catch (e: Exception) {
            // For example a web page from a proxy while the server restarts
            throw CommunityException(CommunityProblem.UNAVAILABLE, e)
        }

    override suspend fun remove(id: String) {
        request(isAboutRecipe = true) { client.delete("$COMMUNITY_RECIPES_URL/$id") { bearerAuth(it) } }
    }

    override suspend fun report(report: ReportRequest) {
        request(isAboutRecipe = true) { token ->
            client.post(COMMUNITY_REPORTS_URL) {
                // Several accounts on one phone count as one report
                header("X-Device-Id", device.deviceId())
                bearerAuth(token)
                contentType(ContentType.Application.Json)
                setBody(report)
            }
        }
    }

    private suspend fun request(isAboutRecipe: Boolean = false, send: suspend (token: String) -> HttpResponse): HttpResponse {
        val response = try {
            session.authorized(send)
        } catch (e: CancellationException) {
            throw e
        } catch (e: SignedOutException) {
            throw CommunityException(CommunityProblem.SIGNED_OUT, e)
        } catch (e: IOException) {
            // Includes the timeouts
            throw CommunityException(CommunityProblem.OFFLINE, e)
        }
        if (response.status.isSuccess()) return response

        val code = try {
            response.body<CommunityErrorResponse>().code
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
        Log.w("CommunityRemoteDataSource", "Community request answered ${response.status.value} $code")
        throw CommunityException(
            when {
                code == "email_unverified" -> CommunityProblem.EMAIL_UNCONFIRMED
                code == "sign_in" || response.status.value == 401 -> CommunityProblem.SIGNED_OUT
                code == "share_limit" || code == "report_limit" -> CommunityProblem.LIMIT
                code == "photo_unavailable" -> CommunityProblem.PHOTO
                code == "invalid" -> CommunityProblem.INVALID
                response.status.value == 404 && isAboutRecipe -> CommunityProblem.NOT_FOUND
                else -> CommunityProblem.UNAVAILABLE
            }
        )
    }
}
