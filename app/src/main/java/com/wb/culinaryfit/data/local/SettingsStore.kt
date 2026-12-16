package com.wb.culinaryfit.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore("settings")

/** App settings. Only the server URL for now; earn-back etc. live on the server profile. */
@Singleton
class SettingsStore @Inject constructor(@ApplicationContext private val context: Context) {

    val serverUrl: Flow<String> = context.dataStore.data.map { it[SERVER_URL] ?: DEFAULT_SERVER_URL }

    suspend fun serverUrlNow(): String = serverUrl.first()

    suspend fun setServerUrl(url: String) {
        context.dataStore.edit { it[SERVER_URL] = url.trim().trimEnd('/') }
    }

    private companion object {
        val SERVER_URL = stringPreferencesKey("server_url")
        // The emulator's alias for the host machine; replace with your deployed URL in Settings.
        const val DEFAULT_SERVER_URL = "http://10.0.2.2:8090"
    }
}
