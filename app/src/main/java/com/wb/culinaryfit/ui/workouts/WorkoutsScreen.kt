package com.wb.culinaryfit.ui.workouts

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
import com.wb.culinaryfit.data.api.WorkoutDto
import com.wb.culinaryfit.ui.common.EmptyState
import com.wb.culinaryfit.ui.common.Loading
import com.wb.culinaryfit.ui.common.Notice
import com.wb.culinaryfit.ui.common.friendly
import com.wb.culinaryfit.ui.common.oneDecimal
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject

@HiltViewModel
class WorkoutsViewModel @Inject constructor(repo: CulinaryRepository) : ViewModel() {
    var workouts by mutableStateOf<List<WorkoutDto>>(emptyList())
        private set
    var note by mutableStateOf<String?>(null)
        private set
    var loading by mutableStateOf(true)
        private set

    init {
        viewModelScope.launch {
            val today = LocalDate.now()
            try {
                val loaded = repo.workouts(today.minusDays(29), today)
                workouts = loaded.value.sortedByDescending { it.startedAt }
                if (loaded.cached) note = "Offline — showing the last synced workouts"
            } catch (e: Exception) {
                note = e.friendly()
            }
            loading = false
        }
    }
}

private val DAY = DateTimeFormatter.ofPattern("EEE d MMM, HH:mm")

/** The last 30 days, newest first, as uploaded from the phone. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutsScreen(vm: WorkoutsViewModel = hiltViewModel()) {
    Scaffold(topBar = { TopAppBar(title = { Text("Workouts") }) }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding)) {
            vm.note?.let { item { Notice(it, modifier = Modifier.padding(16.dp)) } }
            if (vm.loading) item { Loading() }
            else if (vm.workouts.isEmpty()) item {
                EmptyState("No workouts yet", "Sessions you record in Samsung Health show up here after the next sync.")
            }
            items(vm.workouts) { w ->
                val start = Instant.parse(w.startedAt).atZone(ZoneId.systemDefault())
                val details = listOfNotNull("${w.durationMin} min", w.kcal?.let { "$it kcal" },
                    w.distanceM?.takeIf { it > 0 }?.let { "${(it / 1000.0).oneDecimal()} km" })
                ListItem(
                    headlineContent = { Text(w.type.replaceFirstChar { it.uppercase() }) },
                    supportingContent = { Text(details.joinToString(" · ")) },
                    trailingContent = { Text(DAY.format(start), style = MaterialTheme.typography.bodySmall) },
                )
                HorizontalDivider()
            }
        }
    }
}
