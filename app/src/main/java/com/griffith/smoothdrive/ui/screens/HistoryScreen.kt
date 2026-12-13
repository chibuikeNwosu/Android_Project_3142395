package com.griffith.smoothdrive.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.griffith.smoothdrive.R
import com.griffith.smoothdrive.data.Trip
import com.griffith.smoothdrive.ui.components.EmptyCard
import com.griffith.smoothdrive.ui.components.Pill
import com.griffith.smoothdrive.ui.components.ScreenHeader
import com.griffith.smoothdrive.ui.theme.Amber
import com.griffith.smoothdrive.viewmodel.TripsViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatTripDate(millis: Long): String =
    SimpleDateFormat("d MMM yyyy, HH:mm", Locale.getDefault()).format(Date(millis))

/*
 * The colour that sums up a trip: green when it was smooth (2 harsh events per 100 km
 * or fewer), amber for a few, and red for a rough one. These cut-offs are an indicator
 * chosen for this app, not an official standard.
 */
@Composable
private fun eventTone(eventsPer100Km: Double): Color = when {
    eventsPer100Km <= 2.0 -> MaterialTheme.colorScheme.primary
    eventsPer100Km <= 5.0 -> Amber
    else -> MaterialTheme.colorScheme.error
}

/*
 * The Trip History screen. It lists every saved trip, newest first, and the list
 * comes from the database through TripsViewModel, so it updates by itself when a
 * trip is added or deleted. Each trip is a card with a colour stripe showing how
 * smooth the trip was, its title and date, pills for distance and harsh events, and
 * events per 100 km. Tapping a card calls onTripClick, which the navigation graph
 * uses to open the trip's detail screen. A bin icon on each card lets the user delete
 * a trip, after confirming. With no trips, a friendly card says what to do next.
 * All visible text comes from string resources.
 */
@Composable
fun HistoryScreen(
    onTripClick: (Trip) -> Unit,
    modifier: Modifier = Modifier,
    onMessage: (String) -> Unit = {}
) {
    val viewModel: TripsViewModel = viewModel()
    val trips by viewModel.trips.collectAsState()
    val deletedMessage = stringResource(R.string.trip_deleted)

    var tripToDelete by remember { mutableStateOf<Trip?>(null) }

    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ScreenHeader(
            stringResource(R.string.history_title),
            stringResource(R.string.history_subtitle)
        )

        if (trips.isEmpty()) {
            EmptyCard(
                stringResource(R.string.history_empty_title),
                stringResource(R.string.history_empty_body)
            )
        } else {
            // LazyColumn only draws the rows on screen (lecture 11).
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(trips, key = { it.id }) { trip ->
                    // Events per 100 km, zero when there is no distance (avoids dividing by 0).
                    val per100 =
                        if (trip.distanceKm > 0) trip.harshEvents / trip.distanceKm * 100 else 0.0
                    val tone = eventTone(per100)

                    Card(
                        onClick = { onTripClick(trip) },
                        modifier = Modifier.fillMaxWidth().animateItem(),
                        shape = MaterialTheme.shapes.medium,
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        // The stripe on the left is as tall as the card, so the row is
                        // measured by its tallest child.
                        Row(Modifier.height(IntrinsicSize.Min)) {
                            Box(Modifier.width(6.dp).fillMaxHeight().background(tone))
                            Row(
                                modifier = Modifier.weight(1f).padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(trip.title, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        formatTripDate(trip.startedAt),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Pill(
                                            stringResource(
                                                R.string.hero_km_value,
                                                "%.1f".format(trip.distanceKm)
                                            ),
                                            MaterialTheme.colorScheme.surfaceVariant
                                        )
                                        Pill(
                                            stringResource(
                                                R.string.history_events_pill,
                                                trip.harshEvents
                                            ),
                                            tone.copy(alpha = 0.22f)
                                        )
                                    }
                                    Text(
                                        stringResource(
                                            R.string.history_per100,
                                            "%.1f".format(per100)
                                        ),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { tripToDelete = trip }) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = stringResource(R.string.trip_delete_desc)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Deleting is permanent, so the bin icon only sets tripToDelete. The trip is
    // removed only if the user confirms in this dialog, so a stray tap cannot delete one.
    tripToDelete?.let { trip ->
        AlertDialog(
            onDismissRequest = { tripToDelete = null },
            title = { Text(stringResource(R.string.trip_delete_title)) },
            text = { Text(stringResource(R.string.trip_delete_body, trip.title)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteTrip(trip)
                    onMessage(deletedMessage)
                    tripToDelete = null
                }) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { tripToDelete = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}