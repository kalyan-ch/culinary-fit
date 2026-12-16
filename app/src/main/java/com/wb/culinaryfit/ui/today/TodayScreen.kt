package com.wb.culinaryfit.ui.today

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

/** Placeholder until Phase 4 builds the calorie ring from /api/v1/daily-summary. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayScreen(onOpenSettings: () -> Unit) {
    Scaffold(topBar = {
        TopAppBar(title = { Text("Today") }, actions = { TextButton(onOpenSettings) { Text("Settings") } })
    }) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
            Text("Signed in. Daily summary comes in Phase 4.")
        }
    }
}
