package com.wb.culinaryfit

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.wb.culinaryfit.data.api.AuthRepository
import com.wb.culinaryfit.ui.food.LogFoodScreen
import com.wb.culinaryfit.ui.login.LoginScreen
import com.wb.culinaryfit.ui.plan.PlanScreen
import com.wb.culinaryfit.ui.settings.SettingsScreen
import com.wb.culinaryfit.ui.theme.AppColors
import com.wb.culinaryfit.ui.theme.CulinaryFitTheme
import com.wb.culinaryfit.ui.today.TodayScreen
import com.wb.culinaryfit.ui.weight.WeightScreen
import com.wb.culinaryfit.ui.workouts.WorkoutsScreen
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var auth: AuthRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CulinaryFitTheme { AppNav(auth) }
        }
    }
}

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val TABS = listOf(
    Tab("today", "Today", Icons.Default.Home),
    Tab("workouts", "Workouts", Icons.Default.Favorite),
    Tab("weight", "Weight", Icons.Default.DateRange),
    Tab("plan", "Plan", Icons.AutoMirrored.Filled.List),
)

@Composable
private fun AppNav(auth: AuthRepository) {
    val nav = rememberNavController()
    val route = nav.currentBackStackEntryAsState().value?.destination?.route
    Scaffold(
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            if (TABS.any { it.route == route }) NavigationBar(containerColor = AppColors.current.navBar) {
                TABS.forEach { tab ->
                    NavigationBarItem(
                        selected = route == tab.route,
                        onClick = {
                            nav.navigate(tab.route) {
                                popUpTo("today") { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(tab.icon, null) },
                        label = { Text(tab.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    )
                }
            }
        },
    ) { padding ->
        NavHost(nav, startDestination = "start", Modifier.padding(padding)) {
            composable("start") {
                // Go straight to Today when the saved session still works; otherwise sign in.
                LaunchedEffect(Unit) {
                    val user = runCatching { auth.currentUser() }.getOrNull()
                    nav.replaceWith(if (user != null) "today" else "login")
                }
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            }
            composable("login") { LoginScreen(onSignedIn = { nav.replaceWith("today") }) }
            composable("today") {
                TodayScreen(onOpenSettings = { nav.navigate("settings") }, onLogFood = { nav.navigate("log-food") })
            }
            composable("workouts") { WorkoutsScreen() }
            composable("weight") { WeightScreen() }
            composable("plan") { PlanScreen() }
            composable("log-food") { LogFoodScreen(onDone = { nav.popBackStack() }) }
            composable("settings") {
                SettingsScreen(onBack = { nav.popBackStack() }, onSignedOut = { nav.replaceWith("login") })
            }
        }
    }
}

/** Navigate and clear the back stack, for moves like login → today that shouldn't be undone. */
private fun NavController.replaceWith(route: String) = navigate(route) {
    popUpTo(0) { inclusive = true }
}
