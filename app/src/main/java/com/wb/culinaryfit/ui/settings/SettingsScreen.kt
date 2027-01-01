package com.wb.culinaryfit.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.wb.culinaryfit.BuildConfig
import com.wb.culinaryfit.ui.common.Notice
import com.wb.culinaryfit.ui.common.Section
import com.wb.culinaryfit.ui.common.oneDecimal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit, onSignedOut: () -> Unit, vm: SettingsViewModel = hiltViewModel()) {
    Scaffold(topBar = {
        TopAppBar(title = { Text("Settings") }, navigationIcon = { TextButton(onBack) { Text("Back") } })
    }) { padding ->
        Column(
            Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            vm.message?.let { Notice(it) }
            Section("Server") {
                OutlinedTextField(vm.serverUrl, { vm.serverUrl = it }, Modifier.fillMaxWidth(),
                    label = { Text("Server URL") }, singleLine = true)
                Button({ vm.saveServerUrl() }) { Text("Save") }
            }
            Section("Calorie budget") {
                val factor = vm.earnBack
                if (factor == null) {
                    Text("Set up your nutrition profile in Culinary Code to change this.")
                } else {
                    Text("Earn back ${(factor * 100).toInt()}% of active calories (${factor.toDouble().oneDecimal()})")
                    Slider(factor, { vm.earnBack = it }, valueRange = 0f..1f, steps = 9,
                        onValueChangeFinished = { vm.saveEarnBack() })
                }
            }
            Section("Dinner reminder") {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(vm.reminder, { vm.reminder = it }, Modifier.weight(1f),
                        label = { Text("Time (24-hour)") }, singleLine = true)
                    Button({ vm.saveReminder() }) { Text("Set") }
                }
            }
            Section("Health data") {
                if (vm.healthSources.size == 1) Text("Source: ${vm.healthSources.single().label}")
                else vm.healthSources.forEach { source ->
                    val selected = source == vm.healthSource
                    Row(
                        Modifier.fillMaxWidth().selectable(selected, role = Role.RadioButton) {
                            if (!selected) vm.pickSource(source)
                        }.padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        RadioButton(selected, onClick = null)
                        Text(source.label)
                    }
                }
                Text("Last full sync: ${vm.lastSync ?: "never"}")
                Button({ vm.syncNow() }) { Text("Sync now") }
            }
            Section("About") {
                // Set per release by CI (versionName 0.2.<n>); local builds show 0.2.0.
                Text("Culinary Fit ${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})" +
                    if (BuildConfig.DEBUG) " · debug" else "")
                Text("Server: ${vm.serverUrl}", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            OutlinedButton({ vm.signOut(onSignedOut) }) { Text("Sign out") }
        }
    }
}
