package com.wb.culinaryfit.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore("settings")

/** Device settings. The earn-back factor lives on the server profile, not here. */
@Singleton
class SettingsStore @Inject constructor(@ApplicationContext private val context: Context) {

    val serverUrl: Flow<String> = context.dataStore.data.map { it[SERVER_URL] ?: DEFAULT_SERVER_URL }

    suspend fun serverUrlNow(): String = serverUrl.first()

    suspend fun setServerUrl(url: String) {
        context.dataStore.edit { it[SERVER_URL] = url.trim().trimEnd('/') }
    }

    /** When the dinner reminder fires if no dinner is logged. */
    suspend fun reminderTime(): LocalTime =
        LocalTime.ofSecondOfDay(60L * (context.dataStore.data.first()[REMINDER_MINUTES] ?: DEFAULT_REMINDER_MINUTES))

    suspend fun setReminderTime(time: LocalTime) {
        context.dataStore.edit { it[REMINDER_MINUTES] = time.hour * 60 + time.minute }
    }

    /** The last day health data was uploaded in full; null before the first sync. */
    suspend fun lastSync(): LocalDate? = context.dataStore.data.first()[LAST_SYNC]?.let(LocalDate::parse)

    suspend fun setLastSync(day: LocalDate) {
        context.dataStore.edit { it[LAST_SYNC] = day.toString() }
    }

    private companion object {
        val SERVER_URL = stringPreferencesKey("server_url")
        val REMINDER_MINUTES = intPreferencesKey("reminder_minutes")
        val LAST_SYNC = stringPreferencesKey("last_sync")
        const val DEFAULT_REMINDER_MINUTES = 20 * 60
        // The emulator's alias for the host machine; replace with your deployed URL in Settings.
        const val DEFAULT_SERVER_URL = "http://10.0.2.2:8090"
    }
}
