package com.wb.culinaryfit.ui.today

import android.Manifest
import android.os.Build
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.health.connect.client.PermissionController
import androidx.hilt.navigation.compose.hiltViewModel
import com.wb.culinaryfit.data.api.DailySummary
import com.wb.culinaryfit.ui.common.DesignIcons
import com.wb.culinaryfit.ui.common.Notice
import com.wb.culinaryfit.ui.common.Section
import com.wb.culinaryfit.ui.common.mealLabel
import com.wb.culinaryfit.ui.theme.AppColors
import kotlin.math.roundToInt

private val MEALS = listOf("breakfast" to "Breakfast", "lunch" to "Lunch", "dinner" to "Dinner", "snack" to "Snacks")

/**
 * Today, from the "Plate in Saffron and ink" design: calories eaten as a filling plate, a circle
 * per meal, and protein, fiber and budget in one panel. Log food lives in the navigation bar.
 */
@Composable
fun TodayScreen(
    onOpenSettings: () -> Unit, onLogFood: (meal: String?) -> Unit,
    vm: TodayViewModel = hiltViewModel(),
) {
    val healthPermissions = rememberLauncherForActivityResult(
        PermissionController.createRequestPermissionResultContract(),
    ) { vm.refresh() }
    val activity = LocalActivity.current
    val notifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33) notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
    val muted = MaterialTheme.colorScheme.onSurfaceVariant

    // Scrolls when the screen is short or the system text is large; nothing is clipped or shrunk.
    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding()
            .verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Today", fontSize = 28.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            IconButton({ vm.refresh() }) { Icon(DesignIcons.Refresh, "Refresh", tint = muted) }
            IconButton(onOpenSettings) { Icon(DesignIcons.Settings, "Settings", tint = muted) }
        }

        if (vm.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        vm.error?.let { Notice(it, error = true) }
        if (vm.cached) Notice("Offline — showing the last synced numbers")
        if (!vm.healthConnected || vm.changingSource) Section("Where should your health data come from?") {
            Text("Culinary Fit reads steps, active calories, workouts and weight from the one you choose.")
            vm.healthChoices.forEach { (source, problem) ->
                Button({
                    activity?.let { vm.connect(source, it) }
                    if (source.permissions.isNotEmpty()) healthPermissions.launch(source.permissions)
                }, Modifier.fillMaxWidth(), enabled = problem == null) { Text(source.label) }
                Text(problem ?: source.connectHint, style = MaterialTheme.typography.bodySmall, color = muted)
            }
            if (vm.healthConnected) TextButton({ vm.changingSource = false }) { Text("Cancel") }
        } else if (vm.healthChoices.size > 1) Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Health data from ${vm.healthSource?.label}", Modifier.weight(1f), color = muted,
                style = MaterialTheme.typography.bodySmall)
            TextButton({ vm.changingSource = true }) { Text("Change") }
        }

        vm.summary?.let { s ->
            val budget = s.targets.kcal + s.earnedBackKcal
            Plate(eaten = s.eaten.kcal, budget = budget)
            MealRow(mealTotals(vm.log.map { it.mealType to it.kcal }), onLogFood)
            Tracker(s)
            if (s.lowTarget) {
                Notice("Your target is held at a safe minimum. Losing faster than this is worth checking with a doctor.")
            }
        }

        // Planned meals and single items, kept as they were until their place in the new design is settled.
        Section("Meals") {
            if (!vm.loading && vm.planned.isEmpty() && vm.log.isEmpty()) {
                Text("Nothing planned or logged yet. Tap Log food to add what you eat.", color = muted)
            }
            vm.planned.forEach { entry ->
                val eaten = vm.log.any { it.planEntryId == entry.id }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(eaten, { vm.toggleEaten(entry) })
                    Column(Modifier.weight(1f)) {
                        Text(entry.recipeTitle ?: "Recipe")
                        val kcal = entry.nutrition?.perServing?.kcal?.let { (it * entry.servings).roundToInt() }
                        Text("${mealLabel(entry.mealType)} · ${entry.servings} serving(s)" +
                            (kcal?.let { " · $it kcal" } ?: ""), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            vm.log.filter { it.planEntryId == null }.forEach { item ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(item.name)
                        Text("${mealLabel(item.mealType)} · ${item.kcal.roundToInt()} kcal" +
                            if (item.complete) "" else " (partial)", style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton({ vm.delete(item) }) { Icon(Icons.Default.Delete, "Remove") }
                }
            }
        }
    }
}

/** A circle per meal: its kcal once logged, else "+". Tapping opens Log food for that meal. */
@Composable
private fun MealRow(totals: Map<String, Int>, onLogFood: (String?) -> Unit) {
    val colors = AppColors.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MEALS.forEach { (meal, label) ->
            val total = totals[meal]
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).clickable { onLogFood(meal) }
                    .clearAndSetSemantics {
                        contentDescription = if (total != null) "$label, ${kcal(total)} kilocalories" else "Add ${label.lowercase()}"
                        role = Role.Button
                    }
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    Modifier.size(68.dp).clip(CircleShape)
                        .background(if (total != null) colors.eaten else colors.plateWell)
                        .border(5.dp, colors.plateRim, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (total != null) {
                        // Four digits get a slightly smaller size so they fit the circle.
                        Text(kcal(total), color = colors.onEaten, fontWeight = FontWeight.Bold,
                            fontSize = if (total >= 1000) 16.sp else 20.sp, maxLines = 1)
                    } else {
                        Text("+", color = MaterialTheme.colorScheme.primary, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Text(label, fontSize = 15.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
            }
        }
    }
}

/** Protein and fiber bars, then budget, what's left (or over) and activity. */
@Composable
private fun Tracker(s: DailySummary) {
    val colors = AppColors.current
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val budget = s.targets.kcal + s.earnedBackKcal
    val over = s.eaten.kcal - budget
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            Bar("Protein", s.eaten.proteinG, s.targets.proteinG, colors.protein, Modifier.weight(1f))
            Bar("Fiber", s.eaten.fibreG, s.targets.fibreG, colors.fiber, Modifier.weight(1f))
        }
        if (s.targets.fibreG <= 0) {
            Text("Set a fiber target on your meal plan in Culinary Code to track it here.", fontSize = 14.sp, color = muted)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Stat("Budget", "${kcal(s.targets.kcal)} + ${kcal(s.earnedBackKcal)}", "earned", Modifier.weight(1.35f))
            Stat(if (over > 0) "Over" else "Left", kcal(if (over > 0) over else s.remainingKcal), "kcal",
                Modifier.weight(0.8f), valueColor = if (over > 0) MaterialTheme.colorScheme.error else Color.Unspecified)
            Stat("Active", "${kcal(s.activeKcal)} kcal", "${kcal(s.steps)} steps", Modifier.weight(1.2f))
        }
        Text(
            (if (s.targetSource == "plan") "Target from your plan \"${s.planName ?: "this week"}\"" else "Target from your profile") +
                if (s.eaten.complete) "" else " · some meals have partial nutrition",
            fontSize = 13.sp, color = muted,
        )
    }
}

@Composable
private fun Bar(name: String, value: Double, goal: Int, color: Color, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row {
            Text(name, fontSize = 16.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            // No goal yet: grams only.
            Text(if (goal > 0) "${value.roundToInt()} / ${kcal(goal)} g" else "${value.roundToInt()} g", fontSize = 16.sp)
        }
        Box(Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(6.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
            Box(Modifier.fillMaxWidth(barFraction(value, goal)).height(12.dp).clip(RoundedCornerShape(6.dp)).background(color))
        }
    }
}

@Composable
private fun Stat(label: String, value: String, unit: String, modifier: Modifier, valueColor: Color = Color.Unspecified) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, fontSize = 14.sp, color = muted)
        Text(value, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = valueColor)
        Text(unit, fontSize = 14.sp, color = muted)
    }
}
