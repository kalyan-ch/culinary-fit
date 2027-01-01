package com.wb.culinaryfit.data.health

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.request.AggregateGroupByPeriodRequest
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import java.time.LocalDate
import java.time.Period
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt
import kotlin.reflect.KClass

/** Samsung Health shares steps, calories, exercise and weight into Health Connect when allowed in its settings. */
@Singleton
class HealthConnectSource @Inject constructor(@ApplicationContext private val context: Context) : HealthSource {

    override val name = NAME
    override val label = "Health Connect"
    override val connectHint = "In Samsung Health, turn on sharing to Health Connect too."

    private val client by lazy { HealthConnectClient.getOrCreate(context) }

    private val required = setOf(
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class),
        HealthPermission.getReadPermission(ExerciseSessionRecord::class),
        HealthPermission.getReadPermission(DistanceRecord::class),
        HealthPermission.getReadPermission(WeightRecord::class),
    )

    override val permissions = required + setOf(
        HealthPermission.PERMISSION_READ_HEALTH_DATA_HISTORY,
        HealthPermission.PERMISSION_READ_HEALTH_DATA_IN_BACKGROUND,
    )

    override suspend fun problem() = when (HealthConnectClient.getSdkStatus(context)) {
        HealthConnectClient.SDK_AVAILABLE -> null
        HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> "Update Health Connect to read health data."
        else -> "Install Health Connect to read steps, calories, workouts and weight."
    }

    override suspend fun hasPermissions() = problem() == null &&
        client.permissionController.getGrantedPermissions().containsAll(required)

    /** One row per day that has any steps or calories; empty days are skipped, not sent as zeros. */
    override suspend fun dailyActivity(from: LocalDate, to: LocalDate) = client.aggregateGroupByPeriod(
        AggregateGroupByPeriodRequest(
            metrics = setOf(StepsRecord.COUNT_TOTAL, ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL),
            timeRangeFilter = TimeRangeFilter.between(from.atStartOfDay(), to.plusDays(1).atStartOfDay()),
            timeRangeSlicer = Period.ofDays(1),
        ),
    ).mapNotNull { bucket ->
        val steps = bucket.result[StepsRecord.COUNT_TOTAL]
        val kcal = bucket.result[ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL]
        if (steps == null && kcal == null) null
        else DayActivity(bucket.startTime.toLocalDate(), steps?.toInt() ?: 0, kcal?.inKilocalories?.roundToInt() ?: 0)
    }

    /** Calories and distance are summed over each session's time span. */
    override suspend fun workouts(from: LocalDate, to: LocalDate) =
        readAll(ExerciseSessionRecord::class, range(from, to)).map { session ->
            val totals = client.aggregate(AggregateRequest(
                metrics = setOf(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL, DistanceRecord.DISTANCE_TOTAL),
                timeRangeFilter = TimeRangeFilter.between(session.startTime, session.endTime),
            ))
            WorkoutSession(
                id = session.metadata.id,
                start = session.startTime,
                end = session.endTime,
                type = exerciseName(session.exerciseType),
                kcal = totals[ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL]?.inKilocalories?.roundToInt(),
                distanceM = totals[DistanceRecord.DISTANCE_TOTAL]?.inMeters?.roundToInt(),
            )
        }

    override suspend fun weights(from: LocalDate, to: LocalDate) =
        readAll(WeightRecord::class, range(from, to))
            .sortedBy { it.time }
            .map { WeighIn(it.time.atZone(it.zoneOffset ?: ZoneId.systemDefault()).toLocalDate(), it.weight.inKilograms) }

    private fun range(from: LocalDate, to: LocalDate): TimeRangeFilter {
        val zone = ZoneId.systemDefault()
        return TimeRangeFilter.between(from.atStartOfDay(zone).toInstant(), to.plusDays(1).atStartOfDay(zone).toInstant())
    }

    private suspend fun <T : Record> readAll(type: KClass<T>, filter: TimeRangeFilter): List<T> {
        val records = mutableListOf<T>()
        var token: String? = null
        do {
            val page = client.readRecords(ReadRecordsRequest(type, filter, pageToken = token))
            records += page.records
            token = page.pageToken
        } while (token != null)
        return records
    }

    private fun exerciseName(type: Int) = when (type) {
        ExerciseSessionRecord.EXERCISE_TYPE_RUNNING, ExerciseSessionRecord.EXERCISE_TYPE_RUNNING_TREADMILL -> "running"
        ExerciseSessionRecord.EXERCISE_TYPE_WALKING -> "walking"
        ExerciseSessionRecord.EXERCISE_TYPE_HIKING -> "hiking"
        ExerciseSessionRecord.EXERCISE_TYPE_BIKING, ExerciseSessionRecord.EXERCISE_TYPE_BIKING_STATIONARY -> "cycling"
        ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_POOL, ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_OPEN_WATER -> "swimming"
        ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING, ExerciseSessionRecord.EXERCISE_TYPE_WEIGHTLIFTING -> "strength"
        ExerciseSessionRecord.EXERCISE_TYPE_YOGA -> "yoga"
        ExerciseSessionRecord.EXERCISE_TYPE_ELLIPTICAL -> "elliptical"
        ExerciseSessionRecord.EXERCISE_TYPE_HIGH_INTENSITY_INTERVAL_TRAINING -> "hiit"
        else -> "workout"
    }

    companion object {
        const val NAME = "health_connect"
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class HealthModule {
    @Binds @IntoSet
    abstract fun healthSource(source: HealthConnectSource): HealthSource
}
