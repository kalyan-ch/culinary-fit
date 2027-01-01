package com.wb.culinaryfit.ui.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wb.culinaryfit.data.api.AuthRepository
import com.wb.culinaryfit.data.api.CulinaryApi
import com.wb.culinaryfit.data.api.Profile
import com.wb.culinaryfit.data.api.ProfileRequest
import com.wb.culinaryfit.data.health.HealthSource
import com.wb.culinaryfit.data.health.HealthSources
import com.wb.culinaryfit.data.local.SettingsStore
import com.wb.culinaryfit.data.sync.HealthSync
import com.wb.culinaryfit.data.sync.WorkScheduler
import com.wb.culinaryfit.ui.common.friendly
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.time.LocalTime
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val auth: AuthRepository,
    private val settings: SettingsStore,
    private val api: CulinaryApi,
    private val sync: HealthSync,
    private val sources: HealthSources,
    private val scheduler: WorkScheduler,
) : ViewModel() {

    var serverUrl by mutableStateOf("")
    var reminder by mutableStateOf("")
    /** Null until the profile loads, or when there isn't one yet. */
    var earnBack by mutableStateOf<Float?>(null)
    var lastSync by mutableStateOf<String?>(null)
        private set
    val healthSources get() = sources.all
    var healthSource by mutableStateOf<HealthSource?>(null)
        private set
    var message by mutableStateOf<String?>(null)
        private set
    private var profile: Profile? = null

    init {
        viewModelScope.launch { sources.current.collect { healthSource = it } }
        viewModelScope.launch {
            serverUrl = settings.serverUrlNow()
            reminder = settings.reminderTime().toString()
            lastSync = settings.lastSync()?.toString()
            runCatching { api.profile().body() }.onSuccess { p ->
                profile = p
                earnBack = p?.earnBackFactor?.toFloat()
            }
        }
    }

    fun saveServerUrl() = launch("Server URL saved") { settings.setServerUrl(serverUrl) }

    fun saveReminder() = launch("Reminder set for $reminder") {
        val time = runCatching { LocalTime.parse(reminder) }.getOrElse { error("Use 24-hour time, like 20:00") }
        settings.setReminderTime(time)
        scheduler.scheduleReminder(time)
    }

    /** The server's PUT replaces the whole profile, so send it back with only the factor changed. */
    fun saveEarnBack() = launch("Earn-back saved") {
        val p = profile ?: return@launch
        val factor = Math.round((earnBack ?: return@launch) * 10) / 10.0
        api.saveProfile(ProfileRequest(p.sex, p.age, p.heightCm, p.weightKg, p.activity, p.goal, p.diets, factor))
    }

    fun syncNow() = launch("Synced") {
        if (!sync.run()) error("Connect ${healthSource?.label} from the Today screen first")
        lastSync = settings.lastSync()?.toString()
    }

    fun pickSource(source: HealthSource) = launch("Now reading from ${source.label}. Go to Today to connect it.") {
        sync.switchSource(source.name)
        lastSync = null
    }

    fun signOut(onDone: () -> Unit) = viewModelScope.launch {
        scheduler.cancelAll()
        auth.logout()
        onDone()
    }

    private fun launch(success: String, block: suspend () -> Unit) = viewModelScope.launch {
        message = try {
            block()
            success
        } catch (e: Exception) {
            if (e is IllegalStateException) e.message else e.friendly()
        }
    }
}
