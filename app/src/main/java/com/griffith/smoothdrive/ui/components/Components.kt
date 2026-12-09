package com.griffith.smoothdrive.ui.components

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
import com.griffith.smoothdrive.data.WeeklyStats


/*
This file represents a reusable card showing/displaying the week's events per 100 km to ensure proper calculations, trips and distance
it is used on the dashboard and the weekly report so the numbers can never disagree
*/
@Composable
fun WeeklySummaryCard(stats: WeeklyStats, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("For This week", style = MaterialTheme.typography.titleMedium)
            Text(
                "${"%.1f".format(stats.eventsPer100Km)} harsh events per 100 km",
                style = MaterialTheme.typography.headlineSmall
            )
            Text("${stats.trips} trips · ${"%.1f".format(stats.distanceKm)} km")
        }
    }
}