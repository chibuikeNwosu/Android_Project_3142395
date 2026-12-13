package com.griffith.smoothdrive.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.BatteryManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.griffith.smoothdrive.R
import com.griffith.smoothdrive.data.SettingsStore
import com.griffith.smoothdrive.data.Trip
import com.griffith.smoothdrive.data.Vehicle
import com.griffith.smoothdrive.sensors.HarshEventDetector
import com.griffith.smoothdrive.ui.components.ScreenHeader
import com.griffith.smoothdrive.viewmodel.TripsViewModel
import com.griffith.smoothdrive.viewmodel.VehiclesViewModel
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.sqrt
import kotlin.time.Duration.Companion.milliseconds
import android.os.Bundle

/*
 * Returns true when the battery is at 20% or less. It reads the system's latest
 * battery status, which Android keeps ready, so it costs almost nothing and does not
 * need a permission or a listener running in the background.
 */
private fun isBatteryLow(context: Context): Boolean {
    val status = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val level = status?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = status?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
    if (level < 0 || scale <= 0) return false
    return level * 100 / scale <= 20
}

/* This turns a number of seconds into mm:ss, e.g. 125 -> "02:05". */
fun formatDuration(totalSeconds: Int): String =
    "%02d:%02d".format(totalSeconds / 60, totalSeconds % 60)

/*
 * The Live Trip screen, where a trip is recorded. Pressing Start begins a timer and
 * turns on the accelerometer, which counts a harsh event each time the movement
 * passes the threshold from Settings. If the user allows location, GPS adds up the
 * distance while recording; if not, the distance is typed in at the end. On a low
 * battery the sensor and GPS are read less often to save power. The user can pick a
 * vehicle before starting, and it is locked while the trip is recording. Pressing Stop
 * opens a dialog with the distance and saves the trip to the database. The screen also
 * shows a pulsing red dot while recording, so the user can see at a glance that a trip
 * is being tracked. The Start/Stop button is pinned to the bottom, outside the
 * scrolling area, so it is always visible on small screens. All visible text comes
 * from string resources.
 */
@Composable
fun LiveTripScreen(modifier: Modifier = Modifier, onMessage: (String) -> Unit = {}) {
    val context = LocalContext.current
    val savedMessage = stringResource(R.string.trip_saved)
    val discardedMessage = stringResource(R.string.trip_discarded)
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

    // True when this trip started on a low battery, so it samples less often.
    var lowBatteryMode by remember { mutableStateOf(false) }

    // GPS distance. distanceMeters is added up from location updates while recording.
    var distanceMeters by remember { mutableDoubleStateOf(0.0) }
    var showLocationNotice by remember { mutableStateOf(false) }
    var locationGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val sensorManager = remember {
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    }
    val sensor = remember {
        sensorManager.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)
    }
    val locationManager = remember {
        context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    }

    // Resets everything and starts recording. Used by every way a trip can begin.
    fun beginTrip() {
        eventCount = 0
        currentStrength = 0f
        elapsedSeconds = 0
        distanceMeters = 0.0
        startedAt = System.currentTimeMillis()
        lowBatteryMode = isBatteryLow(context)
        isRecording = true
    }

    // Shows Android's permission pop-up. Android 12+ needs fine and coarse requested
    // together. The trip starts either way: without precise permission the distance
    // is simply typed in at the end.
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        locationGranted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true
        beginTrip()
    }

    // Timer: a coroutine tied to this screen (lecture 10). It restarts when
    // isRecording changes and stops by itself when recording ends.
    LaunchedEffect(isRecording) {
        while (isRecording) {
            elapsedSeconds = ((System.currentTimeMillis() - startedAt) / 1000).toInt()
            delay(500.milliseconds)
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
            // A slower rate on a low battery: less accurate, but much less power (lecture 11).
            val sampleRate = if (lowBatteryMode) SensorManager.SENSOR_DELAY_NORMAL
            else SensorManager.SENSOR_DELAY_UI
            sensorManager.registerListener(listener, sensor, sampleRate)
            onDispose { sensorManager.unregisterListener(listener) }
        }
    }

    // GPS listener. Like the sensor, it runs only while recording and is removed when
    // the trip stops or the screen closes, so it never drains the battery (lecture 11).
    DisposableEffect(isRecording, locationGranted) {
        if (!isRecording || !locationGranted) {
            onDispose { }
        } else {
            var last: Location? = null
            val listener = object : LocationListener {
                override fun onLocationChanged(location: Location) {
                    // Ignore poor fixes: they jump around and would add fake distance.
                    if (location.hasAccuracy() && location.accuracy > 50f) return
                    val previous = last
                    if (previous == null) {
                        last = location
                    } else {
                        val step = previous.distanceTo(location)
                        // Ignore tiny moves: GPS drifts a few metres even when parked.
                        if (step >= 3f) {
                            distanceMeters += step
                            last = location
                        }
                    }
                }

                override fun onProviderEnabled(provider: String) {}
                override fun onProviderDisabled(provider: String) {}

                // Older Android versions (before Android 11) still call this method, and
                // crash with an AbstractMethodError if it is missing. It is deprecated
                // and does nothing, but it must exist so the app also runs on older phones.
                @Deprecated("Needed only by Android versions before 11")
                override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
            }
            try {
                // A fix at most every 2 seconds (5 on a low battery) and only after 5
                // metres: enough accuracy for distance without draining the battery.
                val minTimeMs = if (lowBatteryMode) 5000L else 2000L
                locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER, minTimeMs, 5f, listener
                )
            } catch (e: SecurityException) {
                // Permission was taken away while the screen was open: no GPS distance.
            } catch (e: IllegalArgumentException) {
                // The device has no GPS provider (some emulators): no GPS distance.
            }
            onDispose { locationManager.removeUpdates(listener) }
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

    // The outer Column fills the screen and holds two parts: a scrolling area that takes
    // all the space left over (weight 1), and the Start/Stop button below it. Because
    // the button is outside the scrolling area, it never gets pushed off the screen.
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ScreenHeader(
                stringResource(R.string.live_title),
                stringResource(R.string.live_subtitle)
            )

            if (sensor == null) {
                Text(stringResource(R.string.live_no_sensor))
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
                        Text(stringResource(R.string.live_recording))
                    }
                } else {
                    Text(stringResource(R.string.live_ready))
                }

                // Tells the user why readings are less frequent on a low battery.
                if (isRecording && lowBatteryMode) {
                    Text(stringResource(R.string.live_battery_low))
                }

                // Vehicle picker. Locked while recording so the trip keeps one vehicle.
                // The Box makes the menu open right under the button.
                Box {
                    OutlinedButton(
                        onClick = { vehicleMenuOpen = true },
                        enabled = !isRecording,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(selectedVehicle?.name ?: stringResource(R.string.live_choose_vehicle))
                    }
                    DropdownMenu(
                        expanded = vehicleMenuOpen,
                        onDismissRequest = { vehicleMenuOpen = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.live_no_vehicle)) },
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

                Text(
                    stringResource(R.string.live_events, eventCount),
                    style = MaterialTheme.typography.titleLarge
                )
                if (locationGranted) {
                    Text(
                        stringResource(
                            R.string.live_distance_gps,
                            "%.2f".format(distanceMeters / 1000.0)
                        )
                    )
                } else {
                    Text(stringResource(R.string.live_gps_off))
                }
                Text(stringResource(R.string.live_strength, "%.1f".format(currentStrength)))
                Text(stringResource(R.string.live_threshold, "%.1f".format(threshold)))
            }
        }

        // The pinned Start/Stop button. Only shown when the device has the sensor.
        if (sensor != null) {
            Button(
                onClick = {
                    if (!isRecording) {
                        // Explain before asking, if we do not have permission yet.
                        if (locationGranted) beginTrip() else showLocationNotice = true
                    } else {
                        isRecording = false
                        // Pre-fill the distance from GPS. Dot as decimal separator, always.
                        distanceText = if (locationGranted) {
                            "%.2f".format(Locale.US, distanceMeters / 1000.0)
                        } else ""
                        showSaveDialog = true
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    stringResource(
                        if (isRecording) R.string.live_stop else R.string.live_start
                    )
                )
            }
        }
    }

    // Asked before the Android pop-up, so the user knows what the location is used for.
    if (showLocationNotice) {
        AlertDialog(
            onDismissRequest = { showLocationNotice = false },
            title = { Text(stringResource(R.string.location_title)) },
            text = { Text(stringResource(R.string.location_body)) },
            confirmButton = {
                TextButton(onClick = {
                    showLocationNotice = false
                    permissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    )
                }) { Text(stringResource(R.string.location_allow)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    showLocationNotice = false
                    beginTrip()
                }) { Text(stringResource(R.string.location_not_now)) }
            }
        )
    }

    // Shown after Stop. The distance is filled in from GPS when allowed, otherwise typed.
    if (showSaveDialog) {
        val distance = distanceText.replace(',', '.').toDoubleOrNull()
        val distanceValid = distance != null && distance >= 0.0
        // The title is built in the phone's current language when saved.
        val tripTitle = stringResource(
            R.string.trip_title,
            SimpleDateFormat("d MMM, HH:mm", Locale.getDefault()).format(Date(startedAt))
        )

        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text(stringResource(R.string.save_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        stringResource(
                            R.string.save_summary,
                            formatDuration(elapsedSeconds),
                            eventCount
                        )
                    )
                    OutlinedTextField(
                        value = distanceText,
                        onValueChange = { distanceText = it },
                        label = { Text(stringResource(R.string.save_distance_label)) },
                        singleLine = true,
                        isError = distanceText.isNotEmpty() && !distanceValid,
                        supportingText = {
                            if (locationGranted) Text(stringResource(R.string.save_gps_hint))
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = distanceValid,
                    onClick = {
                        tripsViewModel.addTrip(
                            Trip(
                                vehicleId = selectedVehicle?.id ?: 0,
                                title = tripTitle,
                                startedAt = startedAt,
                                durationSeconds = elapsedSeconds,
                                distanceKm = distance ?: 0.0,
                                harshEvents = eventCount
                            )
                        )
                        showSaveDialog = false
                        elapsedSeconds = 0
                        eventCount = 0
                        onMessage(savedMessage)
                    }
                ) { Text(stringResource(R.string.action_save)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    showSaveDialog = false
                    elapsedSeconds = 0
                    eventCount = 0
                    onMessage(discardedMessage)
                }) { Text(stringResource(R.string.save_discard)) }
            }
        )
    }
}