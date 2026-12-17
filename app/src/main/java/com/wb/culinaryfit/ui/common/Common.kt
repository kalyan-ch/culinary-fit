package com.wb.culinaryfit.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import retrofit2.HttpException
import java.io.IOException
import java.util.Locale

/** A short message for a failed load or action. */
fun Throwable.friendly(): String = when (this) {
    is IOException -> "Can't reach the server"
    is HttpException -> when (code()) {
        401 -> "Signed out — sign in again from Settings"
        409 -> "Set up your nutrition profile in Culinary Code first (activity: sedentary, goal: lose)"
        else -> "Server error (${code()})"
    }
    else -> message ?: "Something went wrong"
}

fun mealLabel(mealType: String) = mealType.replaceFirstChar { it.titlecase(Locale.getDefault()) }

fun Double.oneDecimal() = String.format(Locale.getDefault(), "%.1f", this)

/** Banner for errors, cached data and warnings. */
@Composable
fun Notice(text: String, modifier: Modifier = Modifier, error: Boolean = false) {
    Card(
        modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (error) MaterialTheme.colorScheme.errorContainer
            else MaterialTheme.colorScheme.secondaryContainer,
        ),
    ) { Text(text, Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium) }
}

/** A titled card holding a column of content. */
@Composable
fun Section(title: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Card(modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}
