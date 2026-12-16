package com.wb.culinaryfit

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.wb.culinaryfit.data.api.AuthRepository
import com.wb.culinaryfit.ui.login.LoginScreen
import com.wb.culinaryfit.ui.settings.SettingsScreen
import com.wb.culinaryfit.ui.theme.CulinaryFitTheme
import com.wb.culinaryfit.ui.today.TodayScreen
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var auth: AuthRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CulinaryFitTheme {
                Surface(Modifier.fillMaxSize()) { AppNav(auth) }
            }
        }
    }
}

@Composable
private fun AppNav(auth: AuthRepository) {
    val nav = rememberNavController()
    NavHost(nav, startDestination = "start") {
        composable("start") {
            // Go straight to Today when the saved session still works; otherwise sign in.
            LaunchedEffect(Unit) {
                val user = runCatching { auth.currentUser() }.getOrNull()
                nav.replaceWith(if (user != null) "today" else "login")
            }
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        }
        composable("login") { LoginScreen(onSignedIn = { nav.replaceWith("today") }) }
        composable("today") { TodayScreen(onOpenSettings = { nav.navigate("settings") }) }
        composable("settings") {
            SettingsScreen(onBack = { nav.popBackStack() }, onSignedOut = { nav.replaceWith("login") })
        }
    }
}

/** Navigate and clear the back stack, for moves like login → today that shouldn't be undone. */
private fun NavController.replaceWith(route: String) = navigate(route) {
    popUpTo(0) { inclusive = true }
}
