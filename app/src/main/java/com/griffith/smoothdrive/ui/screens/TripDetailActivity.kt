package com.griffith.smoothdrive.ui.screens

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.griffith.smoothdrive.R
import com.griffith.smoothdrive.data.Trip
import com.griffith.smoothdrive.ui.components.ScreenHeader
import com.griffith.smoothdrive.ui.theme.SmoothDriveTheme
import com.griffith.smoothdrive.viewmodel.TripsViewModel
import com.griffith.smoothdrive.viewmodel.VehiclesViewModel
import kotlinx.coroutines.launch

/*
 * This is a second screen, opened with an explicit intent from Trip History. The intent
 * carries only the trip's id, and the screen loads the full trip from the database.
 * That keeps the database as the single source of truth, so what is shown can never
 * be out of date. The activity is declared in the manifest, which is what lets
 * Android start it, and it is not exported, so only this app can open it.
 */
class TripDetailActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val tripId = intent.getIntExtra(EXTRA_TRIP_ID, -1)

        setContent {
            SmoothDriveTheme {
                TripDetailScreen(tripId = tripId, onBack = { finish() })
            }
        }
    }

    companion object {
        const val EXTRA_TRIP_ID = "extra_trip_id"
    }
}

/*
 * Shows one trip's numbers and lets the user write a note or delete it. The trip is
 * loaded in a LaunchedEffect (lecture 10), a coroutine tied to this screen, so the
 * database read never freezes the UI. A progress indicator shows while it loads.
 * Deleting asks for confirmation first, because it cannot be undone. This screen has
 * its own snackbar, because it is a separate activity from the main app. All visible
 * text comes from string resources.
 */
@Composable
fun TripDetailScreen(tripId: Int, onBack: () -> Unit) {
    val snackBarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val tripsViewModel: TripsViewModel = viewModel()
    val vehiclesViewModel: VehiclesViewModel = viewModel()
    val vehicles by vehiclesViewModel.vehicles.collectAsState()

    // Looked up here because a click handler cannot call stringResource.
    val noteSavedMessage = stringResource(R.string.detail_note_saved)

    var trip by remember { mutableStateOf<Trip?>(null) }
    var loaded by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    LaunchedEffect(tripId) {
        trip = tripsViewModel.getTrip(tripId)
        loaded = true
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackBarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            val current = trip

            if (!loaded) {
                CircularProgressIndicator()
            } else if (current == null) {
                ScreenHeader(
                    stringResource(R.string.detail_not_found),
                    stringResource(R.string.detail_not_found_sub)
                )
                Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.detail_back_history))
                }
            } else {
                val per100 = if (current.distanceKm > 0) {
                    current.harshEvents / current.distanceKm * 100
                } else 0.0
                val vehicleName = vehicles.firstOrNull { it.id == current.vehicleId }?.name
                    ?: stringResource(R.string.live_no_vehicle)

                // The note being typed. remember(current.id) gives each trip its own copy.
                var note by remember(current.id) { mutableStateOf(current.note) }

                ScreenHeader(current.title, formatTripDate(current.startedAt))

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            stringResource(
                                R.string.detail_distance,
                                "%.2f".format(current.distanceKm)
                            )
                        )
                        Text(
                            stringResource(
                                R.string.detail_duration,
                                formatDuration(current.durationSeconds)
                            )
                        )
                        Text(stringResource(R.string.detail_events, current.harshEvents))
                        Text(
                            stringResource(R.string.detail_per100, "%.1f".format(per100)),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(stringResource(R.string.detail_vehicle, vehicleName))
                    }
                }

                OutlinedTextField(
                    value = note,
                    // Limit the note to 200 characters, the same idea as the other fields.
                    onValueChange = { if (it.length <= 200) note = it },
                    label = { Text(stringResource(R.string.detail_note_label)) },
                    supportingText = { Text("${note.length}/200") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                // Enabled only when the note has changed, so there is nothing to save by mistake.
                Button(
                    enabled = note != current.note,
                    onClick = {
                        val updated = current.copy(note = note)
                        tripsViewModel.updateTrip(updated)
                        trip = updated
                        scope.launch { snackBarHostState.showSnackbar(noteSavedMessage) }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(stringResource(R.string.detail_save_note)) }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = onBack, modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.detail_back))
                    }
                    OutlinedButton(
                        onClick = { showDeleteDialog = true },
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier.weight(1f)
                    ) { Text(stringResource(R.string.action_delete)) }
                }

                // Deleting is permanent, so it only happens after the user confirms here.
                if (showDeleteDialog) {
                    AlertDialog(
                        onDismissRequest = { showDeleteDialog = false },
                        title = { Text(stringResource(R.string.trip_delete_title)) },
                        text = {
                            Text(stringResource(R.string.trip_delete_body, current.title))
                        },
                        confirmButton = {
                            TextButton(onClick = {
                                tripsViewModel.deleteTrip(current)
                                showDeleteDialog = false
                                onBack()
                            }) { Text(stringResource(R.string.action_delete)) }
                        },
                        dismissButton = {
                            TextButton(onClick = { showDeleteDialog = false }) {
                                Text(stringResource(R.string.action_cancel))
                            }
                        }
                    )
                }
            }
        }
    }
}