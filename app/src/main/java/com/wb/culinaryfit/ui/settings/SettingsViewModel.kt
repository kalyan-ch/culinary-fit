package com.wb.culinaryfit.ui.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wb.culinaryfit.data.api.AuthRepository
import com.wb.culinaryfit.data.local.SettingsStore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val auth: AuthRepository,
    private val settings: SettingsStore,
) : ViewModel() {

    var serverUrl by mutableStateOf("")

    init {
        viewModelScope.launch { serverUrl = settings.serverUrlNow() }
    }

    fun save() = viewModelScope.launch { settings.setServerUrl(serverUrl) }

    fun signOut(onDone: () -> Unit) = viewModelScope.launch {
        auth.logout()
        onDone()
    }
}
