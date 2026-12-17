package com.wb.culinaryfit.data.health

import java.time.Instant
import java.time.LocalDate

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

enum class HealthStatus { Available, UpdateRequired, NotInstalled }

/**
 * Where activity and weight come from. Health Connect today; Samsung's own SDK slots in
 * behind this once its .aar is in app/libs. All ranges are inclusive local days.
 */
interface HealthSource {
    /** Sent to the server as each row's source. */
    val name: String

    fun status(): HealthStatus

    /** Every permission to ask for, including optional ones (history, background). */
    val permissions: Set<String>

    /** True when the reads the app can't work without are granted. */
    suspend fun hasPermissions(): Boolean

    suspend fun dailyActivity(from: LocalDate, to: LocalDate): List<DayActivity>

    suspend fun workouts(from: LocalDate, to: LocalDate): List<WorkoutSession>

    suspend fun weights(from: LocalDate, to: LocalDate): List<WeighIn>
}
