package com.wb.culinaryfit.ui.health

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.wb.culinaryfit.ui.theme.CulinaryFitTheme

/** Health Connect opens this from its permission screen; it must explain how the data is used. */
class PrivacyPolicyActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CulinaryFitTheme {
                Surface(Modifier.fillMaxSize()) {
                    Column(Modifier.safeDrawingPadding().padding(24.dp)) {
                        Text("How Culinary Fit uses health data", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            "Culinary Fit reads your steps, active calories, exercise sessions, distance and weight " +
                                "from Health Connect or Samsung Health. It uploads them only to the Culinary Code server you sign in to, " +
                                "where they are used to show your daily calorie budget, workouts and weight trend. " +
                                "Nothing is shared with anyone else, and the app never writes to either of them.",
                            Modifier.padding(top = 16.dp),
                        )
                    }
                }
            }
        }
    }
}
