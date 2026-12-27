package com.kvrae.easykitchen.data.remote.datasource

import com.kvrae.easykitchen.utils.TRANSLATIONS_URL
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode

/** A translation file as the server sent it. */
data class TranslationDownload(val json: String, val version: String?)

interface TranslationRemoteDataSource {
    /** Null when the server still has [knownVersion]. */
    suspend fun download(language: String, knownVersion: String?): TranslationDownload?
}

class TranslationRemoteDataSourceImpl(private val client: HttpClient) : TranslationRemoteDataSource {
    override suspend fun download(language: String, knownVersion: String?): TranslationDownload? {
        val response = client.get("$TRANSLATIONS_URL/$language") {
            knownVersion?.let { header(HttpHeaders.IfNoneMatch, it) }
        }
        return when (response.status) {
            HttpStatusCode.OK -> TranslationDownload(response.bodyAsText(), response.headers[HttpHeaders.ETag])
            HttpStatusCode.NotModified -> null
            else -> throw Exception("Translations: ${response.status}")
        }
    }
}
