package com.wb.culinaryfit.data.sync

import com.wb.culinaryfit.data.api.ActivityRequest
import com.wb.culinaryfit.data.api.CulinaryApi
import com.wb.culinaryfit.data.api.WeightBatch
import com.wb.culinaryfit.data.api.WeightRequest
import com.wb.culinaryfit.data.api.WorkoutBatch
import com.wb.culinaryfit.data.api.WorkoutRequest
import com.wb.culinaryfit.data.health.HealthSources
import com.wb.culinaryfit.data.local.SettingsStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Duration
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Copies health data to the server. Each run re-sends everything from the day before the last
 * successful sync (a watch can sync late), so a run that fails offline is simply covered by the
 * next one: every upload is an upsert, safe to repeat. The first run backfills [BACKFILL_DAYS].
 */
@Singleton
class HealthSync @Inject constructor(
    private val sources: HealthSources,
    private val api: CulinaryApi,
    private val settings: SettingsStore,
) {
    private val running = Mutex()

    /** False when health permissions aren't granted, so there was nothing to read. */
    suspend fun run(today: LocalDate = LocalDate.now()): Boolean = running.withLock {
        val source = sources.current.first()
        if (!source.hasPermissions()) return false
        val from = maxOf(settings.lastSync()?.minusDays(1) ?: LocalDate.MIN, today.minusDays(BACKFILL_DAYS - 1))

        source.dailyActivity(from, today).forEach {
            api.putActivity(it.day.toString(), ActivityRequest(it.steps, it.activeKcal, source.name))
        }
        source.workouts(from, today).map {
            WorkoutRequest(it.id, it.start.toString(), it.end.toString(), it.type,
                Duration.between(it.start, it.end).toMinutes().toInt(), it.kcal, it.distanceM, source.name)
        }.chunked(BATCH).forEach { api.saveWorkouts(WorkoutBatch(it)) }
        source.weights(from, today).map { WeightRequest(it.day.toString(), it.kg, source.name) }
            .chunked(BATCH).forEach { api.saveWeights(WeightBatch(it)) }

        settings.setLastSync(today)
        true
    }

    /** Waits for a running sync, which would otherwise mark the new source as already synced. */
    suspend fun switchSource(name: String) = running.withLock { settings.setHealthSource(name) }

    private companion object {
        const val BACKFILL_DAYS = 90L
        const val BATCH = 500 // the server's per-request limit
    }
}
