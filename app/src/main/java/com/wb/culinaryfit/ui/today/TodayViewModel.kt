package com.wb.culinaryfit.ui.today

import android.app.Activity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wb.culinaryfit.data.api.CulinaryRepository
import com.wb.culinaryfit.data.api.DailySummary
import com.wb.culinaryfit.data.api.FoodLogEntry
import com.wb.culinaryfit.data.api.Loaded
import com.wb.culinaryfit.data.api.MealPlanEntry
import com.wb.culinaryfit.data.health.HealthSource
import com.wb.culinaryfit.data.health.HealthSources
import com.wb.culinaryfit.data.local.SettingsStore
import com.wb.culinaryfit.data.sync.HealthSync
import com.wb.culinaryfit.data.sync.WorkScheduler
import com.wb.culinaryfit.ui.common.friendly
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class TodayViewModel @Inject constructor(
    private val repo: CulinaryRepository,
    private val sync: HealthSync,
    private val sources: HealthSources,
    private val settings: SettingsStore,
    scheduler: WorkScheduler,
) : ViewModel() {

    var summary by mutableStateOf<DailySummary?>(null)
        private set
    var log by mutableStateOf<List<FoodLogEntry>>(emptyList())
        private set
    var planned by mutableStateOf<List<MealPlanEntry>>(emptyList())
        private set
    var planId by mutableStateOf<String?>(null)
        private set
    var healthConnected by mutableStateOf(true)
        private set
    /** The source in use. */
    var healthSource by mutableStateOf<HealthSource?>(null)
        private set
    /** True while the user is changing an already connected source. */
    var changingSource by mutableStateOf(false)
    /** Each source to choose from, with why it can't be read (null when it can). */
    var healthChoices by mutableStateOf<List<Pair<HealthSource, String?>>>(emptyList())
        private set
    var cached by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var loading by mutableStateOf(false)
        private set

    init {
        scheduler.scheduleSync()
        viewModelScope.launch { scheduler.scheduleReminder(settings.reminderTime()) }
        // Loads at once, and again when another source is picked.
        viewModelScope.launch {
            sources.current.collect {
                healthSource = it
                refresh()
            }
        }
    }

    /** Uploads fresh health data first, so the server's summary includes it. */
    fun refresh() = viewModelScope.launch {
        loading = true
        error = null
        healthChoices = sources.all.map { it to it.problem() }
        // Also asks someone already on the default source, so they find out there's another.
        val chosen = sources.all.size == 1 || settings.healthSource.first() != null
        val synced = runCatching { sync.run() }.getOrDefault(true) // a failed upload isn't a missing permission
        healthConnected = chosen && synced
        val today = LocalDate.now()
        // Each part loads on its own, so a missing profile (no summary) doesn't hide the meals.
        val errors = mutableListOf<Throwable>()
        suspend fun <T> load(fetch: suspend () -> Loaded<T>) = runCatching { fetch() }.onFailure { errors += it }.getOrNull()
        val s = load { repo.summary(today) }
        val food = load { repo.foodLog(today) }
        val plan = load { repo.planFor(today) }
        summary = s?.value
        log = food?.value.orEmpty()
        planId = plan?.value?.id
        planned = plan?.value?.entries.orEmpty().filter { it.plannedDate == today.toString() }
        cached = listOfNotNull(s, food, plan).any { it.cached }
        error = errors.firstOrNull()?.friendly()
        loading = false
    }

    /** Switches to [source] and asks for its permissions; Health Connect's request is launched by the screen. */
    fun connect(source: HealthSource, activity: Activity) = act {
        changingSource = false
        if (settings.healthSource.first() != source.name) sync.switchSource(source.name)
        source.requestPermissions(activity)
    }

    /** Eaten ↔ not eaten for a planned meal; "not eaten" deletes the log entry it made. */
    fun toggleEaten(entry: MealPlanEntry) = act {
        val logged = log.firstOrNull { it.planEntryId == entry.id }
        if (logged != null) repo.api.deleteFood(logged.id) else repo.api.markEaten(planId!!, entry.id)
    }

    fun delete(item: FoodLogEntry) = act { repo.api.deleteFood(item.id) }

    private fun act(block: suspend () -> Unit) = viewModelScope.launch {
        try {
            block()
            refresh()
        } catch (e: Exception) {
            error = e.friendly()
        }
    }
}
