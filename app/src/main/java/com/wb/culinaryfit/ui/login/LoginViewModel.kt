package com.wb.culinaryfit.ui.login

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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

    fun signIn(onSuccess: () -> Unit) = viewModelScope.launch {
        busy = true
        error = null
        try {
            settings.setServerUrl(serverUrl)
            auth.login(email.trim(), password)
            onSuccess()
        } catch (e: HttpException) {
            error = if (e.code() == 401) "Wrong email or password" else "Server error (${e.code()})"
        } catch (e: Exception) {
            error = "Can't reach the server: ${e.message}"
        } finally {
            busy = false
        }
    }
}
