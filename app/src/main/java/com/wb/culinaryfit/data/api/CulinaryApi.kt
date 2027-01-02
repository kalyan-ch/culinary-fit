package com.wb.culinaryfit.data.api

import kotlinx.serialization.Serializable
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

// Shapes from the Culinary Code API. Dates and ids stay strings; decimals are doubles.

@Serializable
data class DailyTargets(val kcal: Int, val proteinG: Int, val carbsG: Int, val fibreG: Int, val fatG: Int)

@Serializable
data class Eaten(
    val kcal: Int, val proteinG: Double, val carbsG: Double, val fatG: Double, val fibreG: Double,
    val complete: Boolean,
)

@Serializable
data class DailySummary(
    val date: String, val targets: DailyTargets, val eaten: Eaten, val steps: Int, val activeKcal: Int,
    val earnBackFactor: Double, val earnedBackKcal: Int, val remainingKcal: Int, val lowTarget: Boolean,
    /** "plan" when today's meal plan sets the calories (named by planName), else "profile". */
    val targetSource: String = "profile", val planName: String? = null,
)

@Serializable
data class FoodLogEntry(
    val id: String, val eatenOn: String, val mealType: String, val recipeId: String? = null,
    val planEntryId: String? = null, val servings: Double, val name: String, val kcal: Double,
    val proteinG: Double? = null, val carbsG: Double? = null, val fatG: Double? = null, val complete: Boolean,
)

@Serializable
data class FoodLogRequest(
    val eatenOn: String, val mealType: String, val recipeId: String? = null, val servings: Double? = null,
    val name: String? = null, val kcal: Int? = null,
)

@Serializable
data class MealPlanSummary(val id: String, val name: String, val startDate: String, val endDate: String)

@Serializable
data class Nutrients(val kcal: Double, val proteinG: Double, val carbsG: Double, val fatG: Double)

@Serializable
data class EntryNutrition(val perServing: Nutrients? = null, val complete: Boolean)

@Serializable
data class MealPlanEntry(
    val id: String, val plannedDate: String, val mealType: String, val servings: Int,
    val recipeId: String? = null, val recipeTitle: String? = null, val nutrition: EntryNutrition? = null,
)

@Serializable
data class MealPlanDetail(
    val id: String, val name: String, val startDate: String, val endDate: String,
    val entries: List<MealPlanEntry>,
)

@Serializable
data class RecipeSummary(val id: String, val title: String)

@Serializable
data class RecipePage(val content: List<RecipeSummary>)

@Serializable
data class Profile(
    val sex: String, val age: Int, val heightCm: Double, val weightKg: Double, val activity: String,
    val diets: List<String>, val earnBackFactor: Double,
)

@Serializable
data class ProfileRequest(
    val sex: String, val age: Int, val heightCm: Double, val weightKg: Double, val activity: String,
    val diets: List<String>, val earnBackFactor: Double,
)

@Serializable
data class ActivityRequest(val steps: Int, val activeKcal: Int, val source: String)

@Serializable
data class ActivityDto(val day: String, val steps: Int, val activeKcal: Int)

@Serializable
data class WeightRequest(val measuredOn: String, val weightKg: Double, val source: String)

@Serializable
data class WeightBatch(val weights: List<WeightRequest>)

@Serializable
data class WeightDto(val measuredOn: String, val weightKg: Double)

@Serializable
data class WorkoutRequest(
    val externalId: String, val startedAt: String, val endedAt: String, val type: String,
    val durationMin: Int, val kcal: Int?, val distanceM: Int?, val source: String,
)

@Serializable
data class WorkoutBatch(val workouts: List<WorkoutRequest>)

@Serializable
data class WorkoutDto(
    val id: String, val startedAt: String, val endedAt: String, val type: String, val durationMin: Int,
    val kcal: Int? = null, val distanceM: Int? = null,
)

/** Reaching the goal weight at one daily deficit; days and reachBy are null when it moves away from it. */
@Serializable
data class Estimate(val dailyDeficitKcal: Int, val days: Int? = null, val reachBy: String? = null, val basedOnDays: Int)

/** Where the user stands against their plan's goal weight; recent is null until a few days are logged. */
@Serializable
data class Progress(
    val currentWeightKg: Double, val weighedOn: String? = null, val goalWeightKg: Double? = null,
    val goal: String, val planName: String? = null, val maintenanceKcal: Int, val targetKcal: Int,
    val planned: Estimate, val recent: Estimate? = null,
)

interface CulinaryApi {
    @GET("api/v1/daily-summary")
    suspend fun dailySummary(@Query("date") date: String): DailySummary

    @GET("api/v1/progress")
    suspend fun progress(@Query("date") date: String): Progress

    @GET("api/v1/food-log")
    suspend fun foodLog(@Query("date") date: String): List<FoodLogEntry>

    @POST("api/v1/food-log")
    suspend fun logFood(@Body request: FoodLogRequest): FoodLogEntry

    @DELETE("api/v1/food-log/{id}")
    suspend fun deleteFood(@Path("id") id: String)

    @POST("api/v1/meal-plans/{planId}/entries/{entryId}/eaten")
    suspend fun markEaten(@Path("planId") planId: String, @Path("entryId") entryId: String): FoodLogEntry

    @GET("api/v1/meal-plans")
    suspend fun mealPlans(): List<MealPlanSummary>

    @GET("api/v1/meal-plans/{id}")
    suspend fun mealPlan(@Path("id") id: String): MealPlanDetail

    @GET("api/v1/recipe")
    suspend fun myRecipes(@Query("q") q: String?, @Query("mine") mine: Boolean = true,
                          @Query("size") size: Int = 30): RecipePage

    /** 204 until a profile exists, hence the Response wrapper. */
    @GET("api/v1/profile")
    suspend fun profile(): Response<Profile>

    @PUT("api/v1/profile")
    suspend fun saveProfile(@Body request: ProfileRequest): Profile

    @PUT("api/v1/activity/{date}")
    suspend fun putActivity(@Path("date") date: String, @Body request: ActivityRequest)

    @GET("api/v1/activity")
    suspend fun activity(@Query("from") from: String, @Query("to") to: String): List<ActivityDto>

    @POST("api/v1/weight")
    suspend fun saveWeights(@Body batch: WeightBatch)

    @GET("api/v1/weight")
    suspend fun weights(@Query("from") from: String, @Query("to") to: String): List<WeightDto>

    @POST("api/v1/workouts")
    suspend fun saveWorkouts(@Body batch: WorkoutBatch)

    @GET("api/v1/workouts")
    suspend fun workouts(@Query("from") from: String, @Query("to") to: String,
                         @Query("zone") zone: String): List<WorkoutDto>
}
