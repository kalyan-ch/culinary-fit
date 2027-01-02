package com.wb.culinaryfit.data.health

import android.app.Activity
import com.wb.culinaryfit.data.local.SettingsStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

data class DayActivity(val day: LocalDate, val steps: Int, val activeKcal: Int)

data class WorkoutSession(
    val id: String,
    val start: Instant,
    val end: Instant,
    val type: String,
    val kcal: Int?,
    val distanceM: Int?,
)

data class WeighIn(val day: LocalDate, val kg: Double)

/** Where activity and weight come from; the user picks one in Settings. All ranges are inclusive local days. */
interface HealthSource {
    /** Sent to the server as each row's source, and stored as the user's choice. */
    val name: String

    /** What the user calls it. */
    val label: String

    /** Extra setup to mention next to the connect button. */
    val connectHint: String

    /** Why it can't be read at all, in words for the user; null when it's ready to connect or read. */
    suspend fun problem(): String?

    /** True when the reads the app can't work without are granted. */
    suspend fun hasPermissions(): Boolean

    /** Health Connect permissions to launch its own request with; empty when [requestPermissions] asks instead. */
    val permissions: Set<String> get() = emptySet()

    suspend fun requestPermissions(activity: Activity) {}

    suspend fun dailyActivity(from: LocalDate, to: LocalDate): List<DayActivity>

    suspend fun workouts(from: LocalDate, to: LocalDate): List<WorkoutSession>

    suspend fun weights(from: LocalDate, to: LocalDate): List<WeighIn>
}

/** Every source in this build, and the one in use: the user's pick, or Health Connect until they pick. */
@Singleton
class HealthSources @Inject constructor(
    sources: Set<@JvmSuppressWildcards HealthSource>,
    settings: SettingsStore,
) {
    /** Samsung Health first when it's there: it has the data first-hand. */
    val all = sources.sortedByDescending { it.label }

    val current: Flow<HealthSource> = settings.healthSource.distinctUntilChanged().map { picked ->
        all.firstOrNull { it.name == picked } ?: all.first { it.name == HealthConnectSource.NAME }
    }
}
