package com.kvrae.easykitchen.data.repository

import android.app.Activity
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException

/** Lets the user pick a Google account and returns its ID token, which the server verifies. */
interface AuthRepository {
    /**
     * [activity] is the current screen: the account chooser can't open from the application context.
     * [serverClientId] is the "Web application" OAuth client id, which must match CLIENT_ID on the server.
     */
    suspend fun getGoogleIdToken(activity: Activity, serverClientId: String): Result<String>
}

class AuthRepositoryImpl : AuthRepository {

    override suspend fun getGoogleIdToken(activity: Activity, serverClientId: String): Result<String> {
        // For a button the user taps: always shows the chooser, and lets them add an account
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(GetSignInWithGoogleOption.Builder(serverClientId).build())
            .build()
        return try {
            val credential = CredentialManager.create(activity).getCredential(activity, request).credential
            if (credential !is CustomCredential ||
                credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                return Result.failure(IllegalStateException("Unexpected credential type"))
            }
            Result.success(GoogleIdTokenCredential.createFrom(credential.data).idToken)
        } catch (e: GetCredentialException) {
            Log.w("AuthRepository", "Google sign-in stopped: ${e.type} ${e.message}")
            Result.failure(e)
        } catch (e: GoogleIdTokenParsingException) {
            Log.e("AuthRepository", "Google returned an unreadable token", e)
            Result.failure(e)
        }
    }
}
