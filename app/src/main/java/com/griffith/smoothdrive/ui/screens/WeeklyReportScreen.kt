package com.griffith.smoothdrive.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.remember
import com.griffith.smoothdrive.ui.components.WeeklySummaryCard
import com.griffith.smoothdrive.data.sampleTrips
import com.griffith.smoothdrive.data.weeklyStatsOf
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.griffith.smoothdrive.data.weeklyStatsFromTrips
import com.griffith.smoothdrive.viewmodel.TripsViewModel

private const val TIPS_URL = "https://www.seai.ie/about/tools/energyacademy"

/*
This file shows the weekly summary with two buttons that use implicit intents, one shares the report as a text, and the other button opens an eco-driving tips page
*/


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
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Weekly Report", style = MaterialTheme.typography.headlineMedium)
        WeeklySummaryCard(stats)

        Button(onClick = {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "SmoothDrive weekly report")
                putExtra(Intent.EXTRA_TEXT, reportText)
            }
            try {
                context.startActivity(Intent.createChooser(sendIntent, "Share report"))
            } catch (e: ActivityNotFoundException) {
                Toast.makeText(context, "No app available to share", Toast.LENGTH_SHORT).show()
            }
        }) { Text("Share report") }

        OutlinedButton(onClick = {
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(TIPS_URL)))
            } catch (e: ActivityNotFoundException) {
                Toast.makeText(context, "No browser available", Toast.LENGTH_SHORT).show()
            }
        }) { Text("Need Some tips on Eco-driving ? check out (SEAI)") }
    }
}