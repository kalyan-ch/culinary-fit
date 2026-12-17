package com.wb.culinaryfit.ui.plan

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wb.culinaryfit.data.api.CulinaryRepository
import com.wb.culinaryfit.data.api.MealPlanDetail
import com.wb.culinaryfit.ui.common.EmptyState
import com.wb.culinaryfit.ui.common.Loading
import com.wb.culinaryfit.ui.common.Notice
import com.wb.culinaryfit.ui.common.friendly
import com.wb.culinaryfit.ui.common.mealLabel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import kotlin.math.roundToInt

private val MEAL_ORDER = listOf("breakfast", "lunch", "dinner", "snack")

@HiltViewModel
class PlanViewModel @Inject constructor(repo: CulinaryRepository) : ViewModel() {
    var plan by mutableStateOf<MealPlanDetail?>(null)
        private set
    var note by mutableStateOf<String?>(null)
        private set
    var loading by mutableStateOf(true)
        private set

    init {
        viewModelScope.launch {
            try {
                val loaded = repo.planFor(LocalDate.now())
                plan = loaded.value
                if (loaded.cached) note = "Offline — showing the last synced plan"
            } catch (e: Exception) {
                note = e.friendly()
            }
            loading = false
        }
    }
}

private val DAY = DateTimeFormatter.ofPattern("EEEE d MMM")

/** This week's plan (or the latest), by day then meal, with per-serving nutrition. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlanScreen(vm: PlanViewModel = hiltViewModel()) {
    Scaffold(topBar = { TopAppBar(title = { Text(vm.plan?.name ?: "Plan") }) }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding)) {
            vm.note?.let { item { Notice(it, modifier = Modifier.padding(16.dp)) } }
            if (vm.loading) item { Loading() }
            else if (vm.plan?.entries.isNullOrEmpty()) item {
                EmptyState("No meals planned", "Make a meal plan in Culinary Code and it shows up here.")
            }
            vm.plan?.entries.orEmpty()
                .sortedWith(compareBy({ it.plannedDate }, { MEAL_ORDER.indexOf(it.mealType) }))
                .groupBy { it.plannedDate }
                .forEach { (day, entries) ->
                    item {
                        Text(DAY.format(LocalDate.parse(day)), style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp))
                    }
                    items(entries) { e ->
                        val n = e.nutrition?.perServing
                        val macros = n?.let {
                            "${it.kcal.roundToInt()} kcal · P ${it.proteinG.roundToInt()} · C ${it.carbsG.roundToInt()} · " +
                                "F ${it.fatG.roundToInt()} g per serving" + if (e.nutrition.complete) "" else " (partial)"
                        } ?: "No nutrition estimate"
                        ListItem(
                            overlineContent = { Text("${mealLabel(e.mealType)} · ${e.servings} serving(s)") },
                            headlineContent = { Text(e.recipeTitle ?: "Recipe") },
                            supportingContent = { Text(macros) },
                        )
                        HorizontalDivider()
                    }
                }
        }
    }
}
