package com.wb.culinaryfit.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wb.culinaryfit.data.api.ActivityDto
import com.wb.culinaryfit.data.api.AuthRepository
import com.wb.culinaryfit.data.api.CulinaryRepository
import com.wb.culinaryfit.data.api.Loaded
import com.wb.culinaryfit.data.api.Profile
import com.wb.culinaryfit.data.api.Progress
import com.wb.culinaryfit.data.api.UserDto
import com.wb.culinaryfit.data.api.WorkoutDto
import com.wb.culinaryfit.ui.common.Notice
import com.wb.culinaryfit.ui.common.Section
import com.wb.culinaryfit.ui.common.friendly
import com.wb.culinaryfit.ui.common.oneDecimal
import com.wb.culinaryfit.ui.today.kcal
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Calories a full day burns before workouts: Mifflin–St Jeor resting burn × 1.2 for everyday movement.
 * The server's budget and progress count a day the same way (TargetCalculator, ProgressService).
 */
fun everydayBurn(p: Profile): Int =
    ((10 * p.weightKg + 6.25 * p.heightCm - 5 * p.age + if (p.sex == "male") 5 else -161) * 1.2).roundToInt()

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val repo: CulinaryRepository,
    private val auth: AuthRepository,
) : ViewModel() {
    var today: LocalDate by mutableStateOf(LocalDate.now())
        private set
    var user by mutableStateOf<UserDto?>(null)
        private set
    var profile by mutableStateOf<Profile?>(null)
        private set
    var progress by mutableStateOf<Progress?>(null)
        private set
    /** The last 7 days, oldest first; days nothing was synced for are missing. */
    var week by mutableStateOf<List<ActivityDto>>(emptyList())
        private set
    /** The last 30 days, newest first. */
    var workouts by mutableStateOf<List<WorkoutDto>>(emptyList())
        private set
    var note by mutableStateOf<String?>(null)
        private set
    var loading by mutableStateOf(true)
        private set

    /** Runs each time the tab opens, so it picks up what has synced since. */
    fun refresh() {
        viewModelScope.launch {
            loading = true
            note = null
            today = LocalDate.now()
            // Each part loads on its own, so one that fails doesn't hide the rest.
            suspend fun <T> load(fetch: suspend () -> Loaded<T>): T? = runCatching { fetch() }
                .onSuccess { if (it.cached) note = "Offline — showing the last synced numbers" }
                .onFailure { note = it.friendly() }
                .getOrNull()?.value
            user = runCatching { auth.currentUser() }.getOrNull()
            profile = load { repo.profile() }
            // The server has no progress without a profile.
            if (profile != null) progress = load { repo.progress(today) }
            week = load { repo.activity(today.minusDays(6), today) }.orEmpty()
            workouts = load { repo.workouts(today.minusDays(29), today) }.orEmpty().sortedByDescending { it.startedAt }
            loading = false
        }
    }
}

private val DAY = DateTimeFormatter.ofPattern("EEE d MMM")
private val DAY_TIME = DateTimeFormatter.ofPattern("EEE d MMM, HH:mm")
private const val FEW = 5

private fun WorkoutDto.start() = Instant.parse(startedAt).atZone(ZoneId.systemDefault())

/** The You tab: calories burned, weight, workouts and the profile the targets come from. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(vm: ProfileViewModel = hiltViewModel()) {
    LaunchedEffect(Unit) { vm.refresh() }
    Scaffold(topBar = { TopAppBar(title = { Text("You") }) }) { padding ->
        Column(
            Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (vm.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            vm.note?.let { Notice(it) }
            BurnedToday(vm.week.firstOrNull { it.day == vm.today.toString() }, vm.profile)
            WeightCard(vm.progress, vm.profile)
            // Kept on screen while refreshing; only the first load has nothing to show yet.
            if (!vm.loading || vm.week.isNotEmpty()) WeekCard(vm.week)
            if (!vm.loading || vm.workouts.isNotEmpty()) WorkoutsCard(vm.workouts)
            if (!vm.loading || vm.profile != null) ProfileCard(vm.user, vm.profile)
        }
    }
}

@Composable
private fun BurnedToday(today: ActivityDto?, profile: Profile?) = Section("Burned today") {
    val active = today?.activeKcal ?: 0
    val everyday = profile?.let(::everydayBurn)
    Big("${kcal((everyday ?: 0) + active)} kcal")
    if (everyday == null) Small("Active calories only.")
    else {
        Fact("Active", "${kcal(active)} kcal")
        Fact("Resting and everyday", "${kcal(everyday)} kcal")
        Small("Resting and everyday is an estimate for the whole day, from your profile.")
    }
    Fact("Steps", kcal(today?.steps ?: 0))
}

@Composable
private fun WeightCard(progress: Progress?, profile: Profile?) {
    val kg = progress?.currentWeightKg ?: profile?.weightKg ?: return
    Section("Current weight") {
        Big("${kg.oneDecimal()} kg")
        Small(progress?.weighedOn?.let { "Weighed ${LocalDate.parse(it).format(DAY)}" } ?: "From your profile")
        progress?.goalWeightKg?.let { goal ->
            Fact("Goal", "${goal.oneDecimal()} kg")
            Fact(if (kg >= goal) "To lose" else "To gain", "${abs(kg - goal).oneDecimal()} kg")
        }
    }
}

@Composable
private fun WeekCard(week: List<ActivityDto>) = Section("Last 7 days") {
    if (week.isEmpty()) {
        Text("No activity synced yet. Choose where your health data comes from on Today.")
        return@Section
    }
    week.asReversed().forEach {
        Fact(LocalDate.parse(it.day).format(DAY), "${kcal(it.activeKcal)} kcal · ${kcal(it.steps)} steps")
    }
    Small("Active calories. Daily average: ${kcal(week.map { it.activeKcal }.average().roundToInt())} kcal, " +
        "${kcal(week.map { it.steps }.average().roundToInt())} steps.")
}

/** The latest few, with the rest of the last 30 days behind a button. */
@Composable
private fun WorkoutsCard(workouts: List<WorkoutDto>) = Section("Workouts") {
    var showAll by rememberSaveable { mutableStateOf(false) }
    if (workouts.isEmpty()) {
        Text("None in the last 30 days. Sessions you record in Samsung Health show up here after the next sync.")
        return@Section
    }
    (if (showAll) workouts else workouts.take(FEW)).forEach { w ->
        Column {
            Fact(w.type.label(), w.start().format(DAY_TIME))
            Small(listOfNotNull("${w.durationMin} min", w.kcal?.let { "${kcal(it)} kcal" },
                w.distanceM?.takeIf { it > 0 }?.let { "${(it / 1000.0).oneDecimal()} km" }).joinToString(" · "))
        }
    }
    if (workouts.size > FEW) TextButton({ showAll = !showAll }) {
        Text(if (showAll) "Show fewer" else "Show all ${workouts.size} from the last 30 days")
    }
}

@Composable
private fun ProfileCard(user: UserDto?, profile: Profile?) = Section("Profile") {
    user?.let { Fact("Name", it.displayName) }
    if (profile == null) {
        Text("Set up your profile on the Culinary Code website to see calories burned and targets.")
        return@Section
    }
    Fact("Age", "${profile.age}")
    Fact("Sex", profile.sex.label())
    Fact("Height", "${profile.heightCm.roundToInt()} cm")
    Fact("Activity level", profile.activity.label())
    if (profile.diets.isNotEmpty()) Fact("Diet", profile.diets.joinToString { it.label() })
    Small("Change these on the Culinary Code website. Your weight updates from your weigh-ins.")
}

private fun String.label() = replace('_', ' ').replaceFirstChar { it.titlecase(Locale.getDefault()) }

@Composable
private fun Big(text: String) = Text(text, style = MaterialTheme.typography.headlineMedium)

@Composable
private fun Small(text: String) = Text(text, style = MaterialTheme.typography.bodySmall,
    color = MaterialTheme.colorScheme.onSurfaceVariant)

/** A label on the left, its value on the right. */
@Composable
private fun Fact(label: String, value: String) = Row(
    Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp),
) {
    Text(label, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(value)
}
