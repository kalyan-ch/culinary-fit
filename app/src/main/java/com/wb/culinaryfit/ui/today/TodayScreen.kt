package com.wb.culinaryfit.ui.today

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import androidx.hilt.navigation.compose.hiltViewModel
import com.wb.culinaryfit.data.api.DailySummary
import com.wb.culinaryfit.data.health.HealthStatus
import com.wb.culinaryfit.ui.theme.AppColors
import com.wb.culinaryfit.ui.common.Notice
import com.wb.culinaryfit.ui.common.Section
import com.wb.culinaryfit.ui.common.mealLabel
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayScreen(onOpenSettings: () -> Unit, onLogFood: () -> Unit, vm: TodayViewModel = hiltViewModel()) {
    val healthPermissions = rememberLauncherForActivityResult(
        PermissionController.createRequestPermissionResultContract(),
    ) { vm.refresh() }
    val notifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33) notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Today") }, actions = {
                IconButton({ vm.refresh() }) { Icon(Icons.Default.Refresh, "Refresh") }
                IconButton(onOpenSettings) { Icon(Icons.Default.Settings, "Settings") }
            })
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = onLogFood, icon = { Icon(Icons.Default.Add, null) },
                text = { Text("Log food") })
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (vm.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            vm.error?.let { Notice(it, error = true) }
            if (vm.cached) Notice("Offline — showing the last synced numbers")
            when {
                vm.healthStatus == HealthStatus.NotInstalled ->
                    Notice("Install Health Connect to read steps, calories, workouts and weight.")
                vm.healthStatus == HealthStatus.UpdateRequired -> Notice("Update Health Connect to read health data.")
                !vm.healthConnected -> Section("Connect your health data") {
                    Text("Allow Culinary Fit to read steps, active calories, workouts and weight from Health Connect. " +
                        "In Samsung Health, turn on sharing to Health Connect too.")
                    Button({ healthPermissions.launch(vm.health.permissions) }) { Text("Connect Health Connect") }
                }
            }
            vm.summary?.let { Budget(it) }

            Section("Meals") {
                if (!vm.loading && vm.planned.isEmpty() && vm.log.isEmpty()) {
                    Text("Nothing planned or logged yet. Tap Log food to add what you eat.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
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
}

@Composable
private fun Budget(s: DailySummary) {
    val budget = s.targets.kcal + s.earnedBackKcal
    Section("Calories") {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Ring(eaten = s.eaten.kcal, budget = budget, remaining = s.remainingKcal)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Budget ${s.targets.kcal} + ${s.earnedBackKcal} earned")
                Text(
                    if (s.targetSource == "plan") "From your plan \"${s.planName ?: "this week"}\"" else "From your profile",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text("Eaten ${s.eaten.kcal}" + if (s.eaten.complete) "" else " (partial)")
                Text("Active ${s.activeKcal} kcal · ${s.steps} steps")
                Text("Protein ${s.eaten.proteinG.roundToInt()} / ${s.targets.proteinG} g",
                    style = MaterialTheme.typography.bodySmall)
            }
        }
    }
    if (s.lowTarget) {
        Notice("Your target is held at a safe minimum. Losing faster than this is worth checking with a doctor.")
    }
}

/** Eaten as a share of today's budget; turns red past it. */
@Composable
private fun Ring(eaten: Int, budget: Int, remaining: Int) {
    val track = MaterialTheme.colorScheme.surfaceVariant
    val fill = if (remaining < 0) MaterialTheme.colorScheme.error else AppColors.current.eaten
    Box(Modifier.size(120.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 12.dp.toPx()
            val arc = Size(size.width - stroke, size.height - stroke)
            val topLeft = Offset(stroke / 2, stroke / 2)
            drawArc(track, 0f, 360f, false, topLeft, arc, style = Stroke(stroke))
            val sweep = if (budget > 0) 360f * (eaten.toFloat() / budget).coerceIn(0f, 1f) else 0f
            drawArc(fill, -90f, sweep, false, topLeft, arc, style = Stroke(stroke, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$remaining", style = MaterialTheme.typography.headlineSmall,
                color = if (remaining < 0) MaterialTheme.colorScheme.error else Color.Unspecified)
            Text("kcal left", style = MaterialTheme.typography.bodySmall)
        }
    }
}
