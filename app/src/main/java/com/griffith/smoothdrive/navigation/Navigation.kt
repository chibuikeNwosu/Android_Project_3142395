package com.griffith.smoothdrive.navigation


import android.content.Intent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.griffith.smoothdrive.ui.screens.TripDetailActivity
import com.griffith.smoothdrive.ui.screens.HistoryScreen
import com.griffith.smoothdrive.ui.screens.SettingsScreen
import com.griffith.smoothdrive.ui.screens.VehiclesScreen
import com.griffith.smoothdrive.ui.screens.WeeklyReportScreen
import com.griffith.smoothdrive.ui.screens.DashboardScreen
import com.griffith.smoothdrive.ui.screens.LiveTripScreen
import com.griffith.smoothdrive.ui.screens.formatTripDate
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically


/*
One place for every screen in the app, so a route is never mistyped in two places.
*/

    object Routes {
        const val DASHBOARD = "dashboard"
        const val LIVE_TRIP = "live_trip"
        const val HISTORY = "history"
        const val VEHICLES = "vehicles"
        const val REPORT = "report"
        const val SETTINGS = "settings"
    }

    data class BottomItem(val route: String, val label: String, val icon: ImageVector)

/*
This is the root of the UI. It builds the bottom navigation bar and the navigation graph
 that swaps in the screen matching the current route.
*/
    @Composable
    fun SmoothDriveApp() {
        val navController = rememberNavController()
        val context = LocalContext.current
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route

        val items = listOf(
            BottomItem(Routes.DASHBOARD, "Dashboard", Icons.Default.Home),
            BottomItem(Routes.HISTORY, "History", Icons.AutoMirrored.Filled.List),
            BottomItem(Routes.VEHICLES, "Vehicles", Icons.Default.Build),
            BottomItem(Routes.SETTINGS, "Settings", Icons.Default.Settings)
        )

        Scaffold(
            bottomBar = {
                NavigationBar {
                    items.forEach { item ->
                        NavigationBarItem(
                            selected = currentRoute == item.route,
                            onClick = {
                                navController.navigate(item.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(item.icon, contentDescription = item.label) },
                            label = { Text(item.label) }
                        )
                    }
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = Routes.DASHBOARD,
                modifier = Modifier.padding(innerPadding),
                enterTransition = { fadeIn(tween(300)) + slideInVertically(tween(300)) { it / 20 } },
                exitTransition = { fadeOut(tween(200)) }
            ) {
                composable(Routes.DASHBOARD) {
                    DashboardScreen(
                        onStartTrip = { navController.navigate(Routes.LIVE_TRIP) },
                        onOpenReport = { navController.navigate(Routes.REPORT) }
                    )
                }
                composable(Routes.HISTORY) {
                    HistoryScreen(onTripClick = { trip ->
                        val intent = Intent(
                            context,
                            TripDetailActivity::class.java
                        ).apply {
                            putExtra(
                                TripDetailActivity.EXTRA_TITLE,
                                trip.title
                            )
                            putExtra(
                                TripDetailActivity.EXTRA_DATE,
                                formatTripDate(trip.startedAt)
                            )
                            putExtra(
                                TripDetailActivity.EXTRA_DISTANCE,
                                trip.distanceKm
                            )
                            putExtra(
                                TripDetailActivity.EXTRA_EVENTS,
                                trip.harshEvents
                            )
                        }
                        context.startActivity(intent)
                    })
                }
                composable(Routes.VEHICLES) { VehiclesScreen() }
                composable(Routes.REPORT) { WeeklyReportScreen() }
                composable(Routes.SETTINGS) { SettingsScreen() }
                composable(Routes.LIVE_TRIP) { LiveTripScreen() }
            }
        }
    }
