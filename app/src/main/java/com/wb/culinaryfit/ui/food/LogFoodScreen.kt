package com.wb.culinaryfit.ui.food

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.wb.culinaryfit.ui.common.Notice
import com.wb.culinaryfit.ui.common.mealLabel
import kotlin.math.roundToInt

private val MEALS = listOf("breakfast", "lunch", "dinner", "snack")
private val TABS = listOf("Plan", "Recipes", "Quick")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogFoodScreen(onDone: () -> Unit, vm: LogFoodViewModel = hiltViewModel()) {
    var tab by remember { mutableIntStateOf(0) }
    Scaffold(topBar = {
        TopAppBar(title = { Text("Log food") }, navigationIcon = { TextButton(onDone) { Text("Back") } })
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            PrimaryTabRow(tab) {
                TABS.forEachIndexed { i, title -> Tab(tab == i, { tab = i }, text = { Text(title) }) }
            }
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                vm.error?.let { Notice(it, error = true) }
                if (tab != 0) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MEALS.forEach { FilterChip(vm.mealType == it, { vm.mealType = it }, { Text(mealLabel(it)) }) }
                    }
                }
            }
            when (tab) {
                0 -> PlanTab(vm, onDone)
                1 -> RecipesTab(vm, onDone)
                else -> QuickTab(vm, onDone)
            }
        }
    }
}

@Composable
private fun PlanTab(vm: LogFoodViewModel, onDone: () -> Unit) {
    if (vm.planned.isEmpty()) {
        Text("No planned meals left to log today.", Modifier.padding(16.dp))
        return
    }
    LazyColumn {
        items(vm.planned) { entry ->
            val kcal = entry.nutrition?.perServing?.kcal?.let { (it * entry.servings).roundToInt() }
            ListItem(
                headlineContent = { Text(entry.recipeTitle ?: "Recipe") },
                supportingContent = {
                    Text("${mealLabel(entry.mealType)} · ${entry.servings} serving(s)" + (kcal?.let { " · $it kcal" } ?: ""))
                },
                modifier = Modifier.clickable { vm.logPlanned(entry, onDone) },
            )
            HorizontalDivider()
        }
    }
}

@Composable
private fun RecipesTab(vm: LogFoodViewModel, onDone: () -> Unit) {
    Column {
        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(vm.query, vm::search, Modifier.weight(1f), label = { Text("Search my recipes") },
                singleLine = true)
            OutlinedTextField(vm.servings, { vm.servings = it }, Modifier.weight(0.4f), label = { Text("Servings") },
                singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
        }
        LazyColumn {
            items(vm.recipes) { recipe ->
                ListItem(headlineContent = { Text(recipe.title) },
                    modifier = Modifier.clickable { vm.logRecipe(recipe, onDone) })
                HorizontalDivider()
            }
        }
    }
}

@Composable
private fun QuickTab(vm: LogFoodViewModel, onDone: () -> Unit) {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(vm.quickName, { vm.quickName = it }, Modifier.fillMaxWidth(), label = { Text("What") },
            singleLine = true)
        OutlinedTextField(vm.quickKcal, { vm.quickKcal = it.filter(Char::isDigit) }, Modifier.fillMaxWidth(),
            label = { Text("Calories (kcal)") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        Button({ vm.logQuick(onDone) }, enabled = vm.quickName.isNotBlank() && vm.quickKcal.isNotBlank()) {
            Text("Log")
        }
    }
}
