package com.kvrae.easykitchen.presentation.login

import android.app.Activity
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.data.remote.dto.User
import com.kvrae.easykitchen.domain.exceptions.AuthException
import com.kvrae.easykitchen.domain.usecases.GoogleSignInUseCase
import com.kvrae.easykitchen.utils.UiText
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** Keeps the user signed in on this phone. */
fun interface SignedInUserStore {
    suspend fun save(user: User)
}

class GoogleAuthViewModel(
    private val googleSignIn: GoogleSignInUseCase,
    private val signedInUser: SignedInUserStore,
) : ViewModel() {
    private val _googleAuthState = MutableStateFlow<GoogleAuthState>(GoogleAuthState.Idle)
    val googleAuthState: StateFlow<GoogleAuthState> = _googleAuthState

    /** [activity] is the current screen: Google can't open its account chooser from the application context. */
    fun signIn(activity: Activity, serverClientId: String) {
        if (_googleAuthState.value is GoogleAuthState.Loading) return
        _googleAuthState.value = GoogleAuthState.Loading
        viewModelScope.launch {
            _googleAuthState.value = googleSignIn(activity, serverClientId).fold(
                onSuccess = { response ->
                    signedInUser.save(response.user)
                    GoogleAuthState.Success(response.user)
                },
                onFailure = ::failureState
            )
        }
    }

    fun resetGoogleAuthState() {
        _googleAuthState.value = GoogleAuthState.Idle
    }

    private fun failureState(error: Throwable): GoogleAuthState = when (error) {
        // Google also reports setup and account problems as "cancelled", with code 16
        is GetCredentialCancellationException ->
            if (error.message.orEmpty().startsWith("[16]")) {
                GoogleAuthState.Error(UiText.Res(R.string.account_google_unavailable))
            } else {
                GoogleAuthState.Idle
            }

        is GetCredentialException ->
            GoogleAuthState.Error(UiText.Res(R.string.account_google_auth_service_unavailable))

        // The server refused the token, so the message about a wrong password doesn't apply
        is AuthException.Login.InvalidCredentials ->
            GoogleAuthState.Error(UiText.Res(R.string.account_google_failed))

        is AuthException -> GoogleAuthState.Error(LoginErrorMessageMapper.mapToUserFriendlyMessage(error))
        else -> GoogleAuthState.Error(UiText.Res(R.string.account_google_failed))
    }
}

sealed class GoogleAuthState {
    data object Idle : GoogleAuthState()
    data object Loading : GoogleAuthState()
    data class Success(val user: User) : GoogleAuthState()
    data class Error(val message: UiText) : GoogleAuthState()
}
