package com.wb.culinaryfit.data.health

import android.app.Activity
import android.content.Context
import com.samsung.android.sdk.health.data.HealthDataService
import com.samsung.android.sdk.health.data.data.AggregateOperation
import com.samsung.android.sdk.health.data.data.HealthDataPoint
import com.samsung.android.sdk.health.data.error.AuthorizationException
import com.samsung.android.sdk.health.data.error.ErrorCode
import com.samsung.android.sdk.health.data.error.HealthDataException
import com.samsung.android.sdk.health.data.error.ResolvablePlatformException
import com.samsung.android.sdk.health.data.permission.AccessType
import com.samsung.android.sdk.health.data.permission.Permission
import com.samsung.android.sdk.health.data.request.AggregateRequest
import com.samsung.android.sdk.health.data.request.DataType
import com.samsung.android.sdk.health.data.request.DataType.ExerciseType.PredefinedExerciseType
import com.samsung.android.sdk.health.data.request.DataTypes
import com.samsung.android.sdk.health.data.request.LocalTimeFilter
import com.samsung.android.sdk.health.data.request.LocalTimeGroup
import com.samsung.android.sdk.health.data.request.LocalTimeGroupUnit
import com.samsung.android.sdk.health.data.request.ReadDataRequest
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

/** Reads Samsung Health directly through its Data SDK. Compiled only when the SDK is in app/libs. */
@Singleton
class SamsungHealthSource @Inject constructor(@ApplicationContext private val context: Context) : HealthSource {

    override val name = "samsung_health"
    override val label = "Samsung Health"
    override val connectHint = "Choose Allow for all four."

    private val store by lazy { HealthDataService.getStore(context) }

    private val required = setOf(
        DataTypes.STEPS, DataTypes.ACTIVITY_SUMMARY, DataTypes.EXERCISE, DataTypes.BODY_COMPOSITION,
    ).map { Permission.of(it, AccessType.READ) }.toSet()

    override suspend fun problem() = try {
        store.getGrantedPermissions(required)
        null
    } catch (e: HealthDataException) {
        describe(e)
    }

    override suspend fun hasPermissions() = try {
        store.getGrantedPermissions(required).containsAll(required)
    } catch (e: HealthDataException) {
        false
    }

    override suspend fun requestPermissions(activity: Activity) {
        store.requestPermissions(required, activity)
    }

    /** One row per day that has any steps or calories; empty days are skipped, not sent as zeros. */
    override suspend fun dailyActivity(from: LocalDate, to: LocalDate): List<DayActivity> {
        val steps = daily(DataType.StepsType.TOTAL, from, to)
        val kcal = daily(DataType.ActivitySummaryType.TOTAL_ACTIVE_CALORIES_BURNED, from, to)
        return (steps.keys + kcal.keys).sorted()
            .map { DayActivity(it, steps[it]?.toInt() ?: 0, kcal[it]?.roundToInt() ?: 0) }
            .filter { it.steps > 0 || it.activeKcal > 0 }
    }

    /** A record can hold several sessions (a triathlon, say); their calories and distance are summed. */
    override suspend fun workouts(from: LocalDate, to: LocalDate) =
        readAll(DataTypes.EXERCISE.readDataRequestBuilder, from, to).map { point ->
            val sessions = point.getValue(DataType.ExerciseType.SESSIONS).orEmpty()
            WorkoutSession(
                id = point.uid,
                start = point.startTime,
                end = point.endTime ?: sessions.maxOfOrNull { it.endTime } ?: point.startTime,
                type = exerciseName(point.getValue(DataType.ExerciseType.EXERCISE_TYPE)),
                kcal = sessions.map { it.calories }.takeIf { it.isNotEmpty() }?.sum()?.roundToInt(),
                distanceM = sessions.mapNotNull { it.distance }.takeIf { it.isNotEmpty() }?.sum()?.roundToInt(),
            )
        }

    override suspend fun weights(from: LocalDate, to: LocalDate) =
        readAll(DataTypes.BODY_COMPOSITION.readDataRequestBuilder, from, to)
            .sortedBy { it.startTime }
            .mapNotNull { point ->
                point.getValue(DataType.BodyCompositionType.WEIGHT)
                    ?.let { WeighIn(point.getStartLocalDateTime().toLocalDate(), it.toDouble()) }
            }

    private fun range(from: LocalDate, to: LocalDate) =
        LocalTimeFilter.of(from.atStartOfDay(), to.plusDays(1).atStartOfDay())

    private suspend fun <T : Any> daily(
        total: AggregateOperation<T, AggregateRequest.LocalTimeBuilder<T>>, from: LocalDate, to: LocalDate,
    ): Map<LocalDate, T> {
        val request = total.requestBuilder
            .setLocalTimeFilterWithGroup(range(from, to), LocalTimeGroup.of(LocalTimeGroupUnit.DAILY, 1))
        val days = mutableMapOf<LocalDate, T>()
        do {
            val page = store.aggregateData(request.build())
            page.dataList.forEach { day -> day.value?.let { days[day.getStartLocalDateTime().toLocalDate()] = it } }
            page.pageToken?.let(request::setPageToken)
        } while (page.pageToken != null)
        return days
    }

    private suspend fun readAll(
        request: ReadDataRequest.DualTimeBuilder<HealthDataPoint>, from: LocalDate, to: LocalDate,
    ): List<HealthDataPoint> {
        request.setLocalTimeFilter(range(from, to))
        val points = mutableListOf<HealthDataPoint>()
        do {
            val page = store.readData(request.build())
            points += page.dataList
            page.pageToken?.let(request::setPageToken)
        } while (page.pageToken != null)
        return points
    }

    private fun describe(e: HealthDataException) = when {
        e is AuthorizationException ->
            "Samsung Health blocked this app. In Samsung Health's developer mode, turn on Developer Mode for Data Read."
        e !is ResolvablePlatformException -> "Samsung Health can't be read right now (${e.errorMessage})."
        e.errorCode == ErrorCode.ERR_PLATFORM_NOT_INSTALLED -> "Install Samsung Health to read health data."
        e.errorCode == ErrorCode.ERR_OLD_VERSION_PLATFORM -> "Update Samsung Health to read health data."
        e.errorCode == ErrorCode.ERR_PLATFORM_DISABLED -> "Samsung Health is turned off. Enable it in Android's app settings."
        else -> "Open Samsung Health and finish setting it up."
    }

    private fun exerciseName(type: PredefinedExerciseType?) = when (type) {
        PredefinedExerciseType.RUNNING, PredefinedExerciseType.TRACK_RUNNING, PredefinedExerciseType.TREADMILL -> "running"
        PredefinedExerciseType.WALKING -> "walking"
        PredefinedExerciseType.HIKING -> "hiking"
        PredefinedExerciseType.BIKING, PredefinedExerciseType.MOUNTAIN_BIKING, PredefinedExerciseType.STATIONARY_BIKING -> "cycling"
        PredefinedExerciseType.POOL_SWIMMING, PredefinedExerciseType.OPEN_WATER_SWIMMING -> "swimming"
        PredefinedExerciseType.WEIGHT_MACHINE, PredefinedExerciseType.CIRCUIT_TRAINING -> "strength"
        PredefinedExerciseType.YOGA -> "yoga"
        PredefinedExerciseType.ELLIPTICAL -> "elliptical"
        else -> "workout"
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class SamsungHealthModule {
    @Binds @IntoSet
    abstract fun samsungHealth(source: SamsungHealthSource): HealthSource
}
