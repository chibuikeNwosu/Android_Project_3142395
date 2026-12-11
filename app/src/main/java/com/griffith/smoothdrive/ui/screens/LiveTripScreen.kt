package com.griffith.smoothdrive.ui.screens

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.widget.Toast
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.griffith.smoothdrive.data.SettingsStore
import com.griffith.smoothdrive.data.Trip
import com.griffith.smoothdrive.data.Vehicle
import com.griffith.smoothdrive.sensors.HarshEventDetector
import com.griffith.smoothdrive.viewmodel.TripsViewModel
import com.griffith.smoothdrive.viewmodel.VehiclesViewModel
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.sqrt
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.alpha
import com.griffith.smoothdrive.ui.components.ScreenHeader

/* This turns a number of seconds into mm:ss, e.g. 125 -> "02:05". */
private fun formatDuration(totalSeconds: Int): String =
    "%02d:%02d".format(totalSeconds / 60, totalSeconds % 60)

/*
 * The Live Trip screen, where a trip is recorded. Pressing Start begins a timer and
 * turns on the accelerometer, which counts a harsh event each time the movement
 * passes the threshold from Settings. The user can pick a vehicle before starting,
 * and it is locked while the trip is recording. Pressing Stop opens a dialog that
 * asks for the distance and saves the trip to the database. The screen also shows a
 * pulsing red dot while recording, so the user can see at a glance that a trip is
 * being tracked.
 */
@Composable
fun LiveTripScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val threshold = remember { SettingsStore(context).load().sensitivity }

    val tripsViewModel: TripsViewModel = viewModel()
    val vehiclesViewModel: VehiclesViewModel = viewModel()
    val vehicles by vehiclesViewModel.vehicles.collectAsState()

    var isRecording by remember { mutableStateOf(false) }
    var eventCount by remember { mutableIntStateOf(0) }
    var currentStrength by remember { mutableFloatStateOf(0f) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var startedAt by remember { mutableLongStateOf(0L) }

    var selectedVehicle by remember { mutableStateOf<Vehicle?>(null) }
    var vehicleMenuOpen by remember { mutableStateOf(false) }

    var showSaveDialog by remember { mutableStateOf(false) }
    var distanceText by remember { mutableStateOf("") }

    val sensorManager = remember {
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    }
    val sensor = remember {
        sensorManager.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)
    }

    // Timer: a coroutine tied to this screen (lecture 10). It restarts when
    // isRecording changes and stops by itself when recording ends.
    LaunchedEffect(isRecording) {
        while (isRecording) {
            elapsedSeconds = ((System.currentTimeMillis() - startedAt) / 1000).toInt()
            delay(500)
        }
    }

    // The sensor listener. It is registered only while a trip is recording and removed
    // as soon as recording stops or the screen closes (lecture 11), so the sensor never
    // keeps running in the background and drains the battery. SENSOR_DELAY_UI is a
    // moderate update rate that is fast enough for harsh events without wasting power.
    DisposableEffect(isRecording) {
        if (!isRecording || sensor == null) {
            onDispose { }
        } else {
            val detector = HarshEventDetector(threshold)
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val x = event.values[0]
                    val y = event.values[1]
                    val z = event.values[2]
                    currentStrength = sqrt(x * x + y * y + z * z)
                    if (detector.isHarshEvent(x, y, z, event.timestamp / 1_000_000L)) {
                        eventCount++
                    }
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
            }
            sensorManager.registerListener(
                listener, sensor, SensorManager.SENSOR_DELAY_UI
            )
            onDispose { sensorManager.unregisterListener(listener) }
        }
    }

    // Drives the pulsing recording dot. The value fades between 25% and 100% and
    // repeats forever, going back and forth. It is only drawn while recording.
    val pulse = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by pulse.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
        label = "pulseAlpha"
    )


    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ScreenHeader("Live Trip", "Record a trip and count harsh events.")

        if (sensor == null) {
            Text("This device has no linear acceleration sensor.")
        } else {
            Text(
                formatDuration(elapsedSeconds),
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.primary
            )
            if (isRecording) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        Modifier
                            .size(12.dp)
                            .alpha(pulseAlpha)
                            .background(MaterialTheme.colorScheme.error, CircleShape)
                    )
                    Text("Recording. Nothing to do, just drive safely.")
                }
            } else {
                Text("Ready when you are")
            }

            // Vehicle picker. Locked while recording so the trip keeps one vehicle.
            // The Box makes the menu open right under the button.
            Box {
                OutlinedButton(
                    onClick = { vehicleMenuOpen = true },
                    enabled = !isRecording,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(selectedVehicle?.name ?: "Choose vehicle (optional)")
                }
                DropdownMenu(
                    expanded = vehicleMenuOpen,
                    onDismissRequest = { vehicleMenuOpen = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("No vehicle") },
                        onClick = { selectedVehicle = null; vehicleMenuOpen = false }
                    )
                    vehicles.forEach { vehicle ->
                        DropdownMenuItem(
                            text = { Text(vehicle.name) },
                            onClick = { selectedVehicle = vehicle; vehicleMenuOpen = false }
                        )
                    }
                }
            }

            Text("$eventCount harsh events", style = MaterialTheme.typography.titleLarge)
            Text("Current strength: ${"%.1f".format(currentStrength)} m/s²")
            Text("Threshold: ${"%.1f".format(threshold)} m/s²")

            Button(
                onClick = {
                    if (!isRecording) {
                        eventCount = 0
                        currentStrength = 0f
                        elapsedSeconds = 0
                        startedAt = System.currentTimeMillis()
                        isRecording = true
                    } else {
                        isRecording = false
                        distanceText = ""
                        showSaveDialog = true
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (isRecording) "Stop" else "Start")
            }
        }
    }

    // Shown after Stop. Distance is typed by the user until GPS is added.
    if (showSaveDialog) {
        val distance = distanceText.replace(',', '.').toDoubleOrNull()
        val distanceValid = distance != null && distance >= 0.0

        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save this trip?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("${formatDuration(elapsedSeconds)} and $eventCount harsh events")
                    OutlinedTextField(
                        value = distanceText,
                        onValueChange = { distanceText = it },
                        label = { Text("Distance (km)") },
                        singleLine = true,
                        isError = distanceText.isNotEmpty() && !distanceValid,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = distanceValid,
                    onClick = {
                        val title = "Trip, " + SimpleDateFormat("d MMM, HH:mm", Locale.getDefault())
                            .format(Date(startedAt))
                        tripsViewModel.addTrip(
                            Trip(
                                vehicleId = selectedVehicle?.id ?: 0,
                                title = title,
                                startedAt = startedAt,
                                durationSeconds = elapsedSeconds,
                                distanceKm = distance ?: 0.0,
                                harshEvents = eventCount
                            )
                        )
                        showSaveDialog = false
                        Toast.makeText(context, "Trip saved", Toast.LENGTH_SHORT).show()
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text("Discard") }
            }
        )
    }
}