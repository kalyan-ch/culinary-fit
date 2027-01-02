package com.wb.culinaryfit.data.api

import com.wb.culinaryfit.data.local.JsonCache
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.nullable
import retrofit2.HttpException
import java.io.IOException
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

/** A value and whether it came from the offline cache instead of the server. */
data class Loaded<T>(val value: T, val cached: Boolean)

/** Reads go to the server and fall back to the last cached copy when it can't be reached. */
@Singleton
class CulinaryRepository @Inject constructor(val api: CulinaryApi, private val cache: JsonCache) {

    suspend fun summary(day: LocalDate) =
        cached("summary-$day", DailySummary.serializer()) { api.dailySummary(day.toString()) }

    suspend fun foodLog(day: LocalDate) =
        cached("food-$day", ListSerializer(FoodLogEntry.serializer())) { api.foodLog(day.toString()) }

    /** The plan covering [day], else the most recent one; null when there are none. */
    suspend fun planFor(day: LocalDate) = cached("plan-$day", MealPlanDetail.serializer().nullable) {
        val plans = api.mealPlans()
        val plan = plans.firstOrNull { day.toString() in it.startDate..it.endDate } ?: plans.firstOrNull()
        plan?.let { api.mealPlan(it.id) }
    }

    suspend fun progress(day: LocalDate) =
        cached("progress-$day", Progress.serializer()) { api.progress(day.toString()) }

    suspend fun weights(from: LocalDate, to: LocalDate) =
        cached("weights", ListSerializer(WeightDto.serializer())) { api.weights(from.toString(), to.toString()) }

    suspend fun workouts(from: LocalDate, to: LocalDate) = cached("workouts", ListSerializer(WorkoutDto.serializer())) {
        api.workouts(from.toString(), to.toString(), ZoneId.systemDefault().id)
    }

    suspend fun activity(from: LocalDate, to: LocalDate) =
        cached("activity", ListSerializer(ActivityDto.serializer())) { api.activity(from.toString(), to.toString()) }

    /** Null until the user sets one up in Culinary Code. */
    suspend fun profile() = cached("profile", Profile.serializer().nullable) {
        api.profile().also { if (!it.isSuccessful) throw HttpException(it) }.body()
    }

    private suspend fun <T> cached(key: String, serializer: KSerializer<T>, fetch: suspend () -> T): Loaded<T> =
        try {
            fetch().also { cache.put(key, serializer, it) }.let { Loaded(it, cached = false) }
        } catch (e: IOException) {
            cache.get(key, serializer)?.let { Loaded(it, cached = true) } ?: throw e
        }
}
