package com.wb.culinaryfit.ui.login

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.wb.culinaryfit.BuildConfig
import com.wb.culinaryfit.data.api.AuthRepository
import com.wb.culinaryfit.data.local.SettingsStore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import retrofit2.HttpException
import javax.inject.Inject

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val auth: AuthRepository,
    private val settings: SettingsStore,
) : ViewModel() {

    var serverUrl by mutableStateOf("")
    var email by mutableStateOf("")
    var password by mutableStateOf("")
    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    init {
        viewModelScope.launch { serverUrl = settings.serverUrlNow() }
    }

    fun signIn(onSuccess: () -> Unit) = attempt(onSuccess) { auth.login(email.trim(), password) }

    /**
     * Shows Android's "Sign in with Google" sheet, then trades the Google ID token for a session.
     * [activity] must be an Activity context: the sheet is shown over it.
     */
    fun signInWithGoogle(activity: Context, onSuccess: () -> Unit) = attempt(onSuccess) {
        val option = GetSignInWithGoogleOption.Builder(BuildConfig.GOOGLE_WEB_CLIENT_ID).build()
        val credential = CredentialManager.create(activity)
            .getCredential(activity, GetCredentialRequest(listOf(option))).credential
        check(credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) { "Unexpected sign-in result" }
        auth.loginWithGoogle(GoogleIdTokenCredential.createFrom(credential.data).idToken)
    }

    private fun attempt(onSuccess: () -> Unit, login: suspend () -> Unit) = viewModelScope.launch {
        busy = true
        error = null
        try {
            settings.setServerUrl(serverUrl)
            login()
            onSuccess()
        } catch (e: GetCredentialCancellationException) {
            // Closed the Google sheet: not an error.
        } catch (e: NoCredentialException) {
            error = "No Google account available. Add one to this phone, or check the app is registered in Google Cloud."
        } catch (e: GetCredentialException) {
            error = "Google sign-in failed: ${e.message ?: e.type}"
        } catch (e: HttpException) {
            error = when (e.code()) {
                401 -> "Wrong email or password, or Google sign-in couldn't be verified"
                409 -> "This account uses Google sign-in. Use Continue with Google."
                else -> "Server error (${e.code()})"
            }
        } catch (e: Exception) {
            error = "Can't reach the server: ${e.message}"
        } finally {
            busy = false
        }
    }
}
