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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.griffith.smoothdrive.data.Trip
import com.griffith.smoothdrive.ui.components.ScreenHeader
import com.griffith.smoothdrive.ui.theme.SmoothDriveTheme
import com.griffith.smoothdrive.viewmodel.TripsViewModel
import com.griffith.smoothdrive.viewmodel.VehiclesViewModel
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch

/*
 * A second screen, opened with an explicit intent from Trip History. The intent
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
 * Deleting asks for confirmation first, because it cannot be undone.
 */
@Composable
fun TripDetailScreen(tripId: Int, onBack: () -> Unit) {
    val context = LocalContext.current
    val snackBarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val tripsViewModel: TripsViewModel = viewModel()
    val vehiclesViewModel: VehiclesViewModel = viewModel()
    val vehicles by vehiclesViewModel.vehicles.collectAsState()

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
                ScreenHeader("Trip not found", "It may have been deleted.")
                Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                    Text("Back to history")
                }
            } else {
                val per100 = if (current.distanceKm > 0) {
                    current.harshEvents / current.distanceKm * 100
                } else 0.0
                val vehicleName =
                    vehicles.firstOrNull { it.id == current.vehicleId }?.name ?: "No vehicle"

                // The note being typed. remember(current.id) gives each trip its own copy.
                var note by remember(current.id) { mutableStateOf(current.note) }

                ScreenHeader(current.title, formatTripDate(current.startedAt))

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Distance: ${"%.2f".format(current.distanceKm)} km")
                        Text("Duration: ${formatDuration(current.durationSeconds)}")
                        Text("Harsh events: ${current.harshEvents}")
                        Text(
                            "Events per 100 km: ${"%.1f".format(per100)}",
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text("Vehicle: $vehicleName")
                    }
                }

                OutlinedTextField(
                    value = note,
                    // Limit the note to 200 characters, the same idea as the other fields.
                    onValueChange = { if (it.length <= 200) note = it },
                    label = { Text("Trip note") },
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
                        scope.launch { snackBarHostState.showSnackbar("Note saved") }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Save note") }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = onBack, modifier = Modifier.weight(1f)) {
                        Text("Back")
                    }
                    OutlinedButton(
                        onClick = { showDeleteDialog = true },
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier.weight(1f)
                    ) { Text("Delete") }
                }

                // Deleting is permanent, so it only happens after the user confirms here.
                if (showDeleteDialog) {
                    AlertDialog(
                        onDismissRequest = { showDeleteDialog = false },
                        title = { Text("Delete this trip?") },
                        text = { Text("${current.title} will be removed permanently.") },
                        confirmButton = {
                            TextButton(onClick = {
                                tripsViewModel.deleteTrip(current)
                                showDeleteDialog = false
                                onBack()
                            }) { Text("Delete") }
                        },
                        dismissButton = {
                            TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
                        }
                    )
                }
            }
        }
    }
}