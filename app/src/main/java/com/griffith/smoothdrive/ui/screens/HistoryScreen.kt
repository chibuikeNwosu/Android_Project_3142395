package com.griffith.smoothdrive.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.griffith.smoothdrive.data.Trip
import com.griffith.smoothdrive.viewmodel.TripsViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/* Formats a stored time (milliseconds) as text, e.g. "29 Nov 2026, 22:40". */
fun formatTripDate(millis: Long): String =
    SimpleDateFormat("d MMM yyyy, HH:mm", Locale.getDefault()).format(Date(millis))

/*
 * Lists every saved trip, newest first. The list comes from the database through
 * TripsViewModel, so it updates by itself when a trip is added or deleted.
 */
@Composable
fun HistoryScreen(onTripClick: (Trip) -> Unit, modifier: Modifier = Modifier) {
    val viewModel: TripsViewModel = viewModel()
    val trips by viewModel.trips.collectAsState()

    // Which trip the user asked to delete. null means no dialog is showing.
    var tripToDelete by remember { mutableStateOf<Trip?>(null) }

    if (trips.isEmpty()) {
        Box(
            modifier = modifier.fillMaxSize().padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("No trips yet. Record one from Live Trip.")
        }
    } else {
        // LazyColumn only draws the rows on screen (lecture 11).
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(trips, key = { it.id }) { trip ->
                // Events per 100 km, zero when there is no distance (avoids dividing by 0).
                val per100 =
                    if (trip.distanceKm > 0) trip.harshEvents / trip.distanceKm * 100 else 0.0

                Card(
                    onClick = { onTripClick(trip) },
                    modifier = Modifier.fillMaxWidth().animateItem()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(trip.title, style = MaterialTheme.typography.titleMedium)
                            Text(formatTripDate(trip.startedAt))
                            Text("${"%.1f".format(trip.distanceKm)} km, ${trip.harshEvents} harsh events")
                            Text(
                                "${"%.1f".format(per100)} events / 100 km",
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = { tripToDelete = trip }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete trip")
                        }
                    }
                }
            }
        }
    }

    // Confirmation, so a stray tap cannot delete a trip.
    tripToDelete?.let { trip ->
        AlertDialog(
            onDismissRequest = { tripToDelete = null },
            title = { Text("Delete this trip?") },
            text = { Text("${trip.title} will be removed permanently.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteTrip(trip)
                    tripToDelete = null
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { tripToDelete = null }) { Text("Cancel") }
            }
        )
    }
}