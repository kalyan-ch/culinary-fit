package com.wb.culinaryfit

import android.os.Bundle
import com.wb.culinaryfit.ui.common.DesignIcons
import androidx.navigation.navArgument
import androidx.navigation.NavType
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
    Tab("today", "Today", DesignIcons.Today),
    Tab("workouts", "Workouts", DesignIcons.Workouts),
    Tab("weight", "Weight", DesignIcons.Weight),
    Tab("plan", "Plan", DesignIcons.Plan),
)

/** Today, Workouts, then Log food as a saffron button in the middle, then Weight and Plan. */
@Composable
private fun BottomBar(route: String?, onTab: (String) -> Unit, onLogFood: () -> Unit) {
    val itemColors = NavigationBarItemDefaults.colors(
        selectedIconColor = MaterialTheme.colorScheme.primary,
        selectedTextColor = MaterialTheme.colorScheme.primary,
        indicatorColor = Color.Transparent,
        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    NavigationBar(containerColor = AppColors.current.navBar, tonalElevation = 0.dp) {
        @Composable
        fun RowScope.tab(t: Tab) = NavigationBarItem(
            selected = route == t.route,
            onClick = { onTab(t.route) },
            icon = { Icon(t.icon, null) },
            label = { Text(t.label, fontWeight = if (route == t.route) FontWeight.Bold else FontWeight.Medium) },
            colors = itemColors,
        )
        tab(TABS[0])
        tab(TABS[1])
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            Column(
                Modifier.size(width = 68.dp, height = 60.dp).clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .clickable(onClickLabel = "Log food", role = Role.Button, onClick = onLogFood),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                val ink = MaterialTheme.colorScheme.onPrimaryContainer
                Icon(DesignIcons.Add, null, tint = ink)
                Text("Log food", color = ink, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
        tab(TABS[2])
        tab(TABS[3])
    }
}

@Composable
private fun AppNav(auth: AuthRepository) {
    val nav = rememberNavController()
    val route = nav.currentBackStackEntryAsState().value?.destination?.route
    Scaffold(
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            if (TABS.any { it.route == route }) BottomBar(
                route = route,
                onTab = { tab ->
                    nav.navigate(tab) {
                        popUpTo("today") { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                onLogFood = { nav.navigate("log-food") },
            )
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
                TodayScreen(
                    onOpenSettings = { nav.navigate("settings") },
                    onLogFood = { meal -> nav.navigate(if (meal == null) "log-food" else "log-food?meal=$meal") },
                )
            }
            composable("workouts") { WorkoutsScreen() }
            composable("weight") { WeightScreen() }
            composable("plan") { PlanScreen() }
            // ?meal= preselects the meal, from Today's meal circles.
            composable(
                "log-food?meal={meal}",
                arguments = listOf(navArgument("meal") { type = NavType.StringType; nullable = true; defaultValue = null }),
            ) { LogFoodScreen(onDone = { nav.popBackStack() }) }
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
