package com.wb.culinaryfit.ui.weight

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wb.culinaryfit.data.api.CulinaryRepository
import com.wb.culinaryfit.data.api.Progress
import com.wb.culinaryfit.ui.common.EmptyState
import com.wb.culinaryfit.ui.common.Loading
import com.wb.culinaryfit.ui.common.Notice
import com.wb.culinaryfit.ui.common.Section
import com.wb.culinaryfit.ui.common.friendly
import com.wb.culinaryfit.ui.common.oneDecimal
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import javax.inject.Inject

/** A weigh-in and the 7-day moving average ending on its day. */
data class WeightPoint(val day: LocalDate, val kg: Double, val avg: Double)

/** Average of the weigh-ins in the 7 days ending on each one's day (fewer at the start). */
fun movingAverage(points: List<Pair<LocalDate, Double>>): List<WeightPoint> = points.map { (day, kg) ->
    val window = points.filter { (d, _) -> !d.isAfter(day) && d.isAfter(day.minusDays(7)) }
    WeightPoint(day, kg, window.map { it.second }.average())
}

@HiltViewModel
class WeightViewModel @Inject constructor(repo: CulinaryRepository) : ViewModel() {
    var points by mutableStateOf<List<WeightPoint>>(emptyList())
        private set
    var note by mutableStateOf<String?>(null)
        private set
    var loading by mutableStateOf(true)
        private set
    var progress by mutableStateOf<Progress?>(null)
        private set

    init {
        viewModelScope.launch {
            val today = LocalDate.now()
            try {
                // Progress needs a profile; without one the goal card just doesn't show.
                progress = runCatching { repo.progress(today).value }.getOrNull()
                val loaded = repo.weights(today.minusDays(89), today)
                points = movingAverage(loaded.value.map { LocalDate.parse(it.measuredOn) to it.weightKg })
                if (loaded.cached) note = "Offline — showing the last synced weigh-ins"
            } catch (e: Exception) {
                note = e.friendly()
            }
            loading = false
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeightScreen(vm: WeightViewModel = hiltViewModel()) {
    Scaffold(topBar = { TopAppBar(title = { Text("Weight") }) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            vm.note?.let { Notice(it) }
            vm.progress?.let { GoalCard(it) }
            val points = vm.points
            if (vm.loading) {
                Loading()
                return@Column
            }
            if (points.isEmpty()) {
                EmptyState("No weigh-ins yet", "Weigh yourself with Samsung Health (or a connected scale) and it appears here.")
                return@Column
            }
            val latest = points.last()
            val monthAgo = points.lastOrNull { !it.day.isAfter(latest.day.minusDays(30)) } ?: points.first()
            val change = latest.avg - monthAgo.avg
            Section("Trend") {
                Text("${latest.avg.oneDecimal()} kg", style = MaterialTheme.typography.headlineMedium)
                Text("7-day average · ${if (change <= 0) "" else "+"}${change.oneDecimal()} kg since ${monthAgo.day}",
                    style = MaterialTheme.typography.bodyMedium)
                WeightChart(points, Modifier.fillMaxWidth().height(200.dp))
                Text("Dots: weigh-ins · line: 7-day average · last 90 days", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

/** Dots for each weigh-in, a line for the average; the y range fits the data with a little room. */
@Composable
private fun WeightChart(points: List<WeightPoint>, modifier: Modifier) {
    val dot = MaterialTheme.colorScheme.outline
    val line = MaterialTheme.colorScheme.primary
    Canvas(modifier) {
        val first = points.first().day
        val days = maxOf(1L, ChronoUnit.DAYS.between(first, points.last().day)).toFloat()
        val low = points.minOf { minOf(it.kg, it.avg) } - 0.5
        val high = points.maxOf { maxOf(it.kg, it.avg) } + 0.5
        fun at(day: LocalDate, kg: Double) = Offset(
            size.width * ChronoUnit.DAYS.between(first, day) / days,
            (size.height * (1 - (kg - low) / (high - low))).toFloat(),
        )
        points.forEach { drawCircle(dot, 3.dp.toPx(), at(it.day, it.kg)) }
        val path = Path()
        points.forEachIndexed { i, p ->
            val o = at(p.day, p.avg)
            if (i == 0) path.moveTo(o.x, o.y) else path.lineTo(o.x, o.y)
        }
        drawPath(path, line, style = Stroke(2.dp.toPx()))
    }
}

private val REACH = java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy")

/** When the plan's goal weight is reached: at the planned deficit, and at the recently logged one. */
@Composable
private fun GoalCard(p: Progress) {
    Section("Goal") {
        val goal = p.goalWeightKg
        if (goal == null) {
            Text("Set a goal weight on your meal plan in Culinary Code to see when you'll reach it.")
            return@Section
        }
        Text("${goal.oneDecimal()} kg", style = MaterialTheme.typography.headlineMedium)
        Text("${(p.currentWeightKg - goal).let { if (it >= 0) it.oneDecimal() + " kg to lose" else (-it).oneDecimal() + " kg to gain" }}" +
            (p.planName?.let { " · $it" } ?: ""), style = MaterialTheme.typography.bodyMedium)
        Estimate("As planned", "${p.targetKcal} kcal a day vs ${p.maintenanceKcal} to maintain", p.planned)
        val recent = p.recent
        if (recent == null) {
            Text("Log a few days of food to see the date at your actual pace.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            Estimate("At your recent pace", "over the last ${recent.basedOnDays} logged days", recent)
        }
    }
}

@Composable
private fun Estimate(title: String, basis: String, e: com.wb.culinaryfit.data.api.Estimate) {
    val deficit = if (e.dailyDeficitKcal >= 0) "${e.dailyDeficitKcal} kcal a day under" else "${-e.dailyDeficitKcal} kcal a day over"
    Column {
        Text(title, style = MaterialTheme.typography.titleSmall)
        Text(
            when {
                e.days == 0 -> "You're there"
                e.reachBy != null -> "${LocalDate.parse(e.reachBy).format(REACH)} · ${e.days} days"
                else -> "Not at this rate: it moves away from the goal"
            },
            style = MaterialTheme.typography.titleLarge,
        )
        Text("$deficit, $basis", style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
