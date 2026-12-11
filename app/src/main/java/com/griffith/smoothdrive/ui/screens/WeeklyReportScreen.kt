package com.griffith.smoothdrive.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.griffith.smoothdrive.ui.components.WeeklySummaryCard
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.griffith.smoothdrive.data.weeklyStatsFromTrips
import com.griffith.smoothdrive.viewmodel.TripsViewModel
import com.griffith.smoothdrive.ui.components.ScreenHeader

private const val TIPS_URL = "https://www.seai.ie/about/tools/energyacademy"



@Composable
fun WeeklyReportScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current

    val tripsViewModel: TripsViewModel = viewModel()
    val trips by tripsViewModel.trips.collectAsState()

    val stats =  weeklyStatsFromTrips(trips)
    val reportText = "SmoothDrive weekly report\n" +
            "Trips: ${stats.trips}\n" +
            "Distance: ${"%.1f".format(stats.distanceKm)} km\n" +
            "Harsh events: ${stats.harshEvents}\n" +
            "Events per 100 km: ${"%.1f".format(stats.eventsPer100Km)}"

    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ScreenHeader("Weekly Report", "Progress for your whole fleet.")
        WeeklySummaryCard(stats)

        Button(
            onClick = { /* keep your existing share code here */ },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Share report") }

        OutlinedButton(
            onClick = { /* keep your existing tips code here */ },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Eco-driving tips (SEAI)") }
    }
}