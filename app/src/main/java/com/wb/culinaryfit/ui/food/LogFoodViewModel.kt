package com.wb.culinaryfit.ui.food

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wb.culinaryfit.data.api.CulinaryRepository
import com.wb.culinaryfit.data.api.FoodLogRequest
import com.wb.culinaryfit.data.api.MealPlanEntry
import com.wb.culinaryfit.data.api.RecipeSummary
import com.wb.culinaryfit.ui.common.friendly
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject

@HiltViewModel
class LogFoodViewModel @Inject constructor(
    private val repo: CulinaryRepository,
    saved: SavedStateHandle,
) : ViewModel() {

    private val today = LocalDate.now()

    /** The meal tapped on Today, else a guess from the time of day. */
    var mealType by mutableStateOf(saved.get<String>("meal") ?: guessMeal(LocalTime.now()))
    var servings by mutableStateOf("1")
    var query by mutableStateOf("")
        private set
    var recipes by mutableStateOf<List<RecipeSummary>>(emptyList())
        private set
    /** Today's planned meals that aren't logged yet. */
    var planned by mutableStateOf<List<MealPlanEntry>>(emptyList())
        private set
    var quickName by mutableStateOf("")
    var quickKcal by mutableStateOf("")
    var error by mutableStateOf<String?>(null)
        private set
    private var planId: String? = null
    private var search: Job? = null

    init {
        viewModelScope.launch {
            try {
                val plan = repo.planFor(today).value
                val logged = repo.foodLog(today).value.mapNotNull { it.planEntryId }.toSet()
                planId = plan?.id
                planned = plan?.entries.orEmpty().filter { it.plannedDate == today.toString() && it.id !in logged }
            } catch (e: Exception) {
                error = e.friendly()
            }
        }
        search("")
    }

    /** Debounced, so each keystroke doesn't hit the server. */
    fun search(text: String) {
        query = text
        search?.cancel()
        search = viewModelScope.launch {
            delay(300)
            runCatching { repo.api.myRecipes(text.ifBlank { null }).content }
                .onSuccess { recipes = it }.onFailure { error = it.friendly() }
        }
    }

    fun logPlanned(entry: MealPlanEntry, done: () -> Unit) = save(done) { repo.api.markEaten(planId!!, entry.id) }

    fun logRecipe(recipe: RecipeSummary, done: () -> Unit) = save(done) {
        repo.api.logFood(FoodLogRequest(today.toString(), mealType, recipeId = recipe.id,
            servings = servings.toDoubleOrNull() ?: 1.0))
    }

    fun logQuick(done: () -> Unit) = save(done) {
        repo.api.logFood(FoodLogRequest(today.toString(), mealType, name = quickName.trim(),
            kcal = quickKcal.toIntOrNull() ?: 0))
    }

    private fun save(done: () -> Unit, call: suspend () -> Unit) = viewModelScope.launch {
        try {
            call()
            done()
        } catch (e: Exception) {
            error = e.friendly()
        }
    }

    private fun guessMeal(now: LocalTime) = when {
        now.hour < 11 -> "breakfast"
        now.hour < 15 -> "lunch"
        now.hour < 17 -> "snack"
        else -> "dinner"
    }
}
