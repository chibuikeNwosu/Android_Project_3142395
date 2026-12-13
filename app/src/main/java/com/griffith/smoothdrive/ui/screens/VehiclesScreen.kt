package com.griffith.smoothdrive.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.griffith.smoothdrive.R
import com.griffith.smoothdrive.data.Vehicle
import com.griffith.smoothdrive.ui.components.CarBadge
import com.griffith.smoothdrive.ui.components.EmptyCard
import com.griffith.smoothdrive.ui.components.Pill
import com.griffith.smoothdrive.ui.components.ScreenHeader
import com.griffith.smoothdrive.viewmodel.VehiclesViewModel

/*
 * The Vehicles screen. It lists every vehicle stored in the database as a card with a
 * car badge, a fuel pill and its figures, and lets the user add, edit and delete them.
 * Adding and editing share one form dialog, so the two always behave the same way.
 * Deleting asks for confirmation first, because it cannot be undone. The list comes
 * from VehiclesViewModel as state, so it updates by itself after every change. After
 * each change, onMessage asks the main screen to show a snackbar. With no vehicles, a
 * friendly card says what to do next. All visible text comes from string resources.
 */
@Composable
fun VehiclesScreen(
    modifier: Modifier = Modifier,
    onMessage: (String) -> Unit = {},
    viewModel: VehiclesViewModel = viewModel()
) {
    val vehicles by viewModel.vehicles.collectAsState()
    // Looked up while drawing, because a click handler cannot call stringResource.
    val addedMessage = stringResource(R.string.vehicle_added)
    val updatedMessage = stringResource(R.string.vehicle_updated)

    // The form is shown when showForm is true. editing holds the vehicle being
    // changed, or null when the user is adding a new one.
    var showForm by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Vehicle?>(null) }
    var vehicleToDelete by remember { mutableStateOf<Vehicle?>(null) }

    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ScreenHeader(
            stringResource(R.string.vehicles_title),
            stringResource(R.string.vehicles_subtitle)
        )

        Button(
            onClick = { editing = null; showForm = true },
            modifier = Modifier.fillMaxWidth()
        ) { Text(stringResource(R.string.vehicles_add)) }

        if (vehicles.isEmpty()) {
            EmptyCard(
                stringResource(R.string.vehicles_empty_title),
                stringResource(R.string.vehicles_empty_body)
            )
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(vehicles, key = { it.id }) { vehicle ->
                Card(
                    modifier = Modifier.fillMaxWidth().animateItem(),
                    shape = MaterialTheme.shapes.medium,
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CarBadge(
                            background = MaterialTheme.colorScheme.primaryContainer,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            size = 44.dp
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(vehicle.name, style = MaterialTheme.typography.titleMedium)
                            Pill(fuelLabel(vehicle.fuelType), fuelPillColor(vehicle.fuelType))
                            Text(
                                stringResource(
                                    R.string.vehicle_baseline_pill,
                                    vehicle.baselineLitresPer100Km.toString()
                                ),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                stringResource(
                                    R.string.vehicle_co2,
                                    vehicle.co2KgPerLitre.toString()
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { editing = vehicle; showForm = true }) {
                            Icon(
                                Icons.Default.Edit,
                                contentDescription = stringResource(R.string.vehicle_edit)
                            )
                        }
                        IconButton(onClick = { vehicleToDelete = vehicle }) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = stringResource(R.string.vehicle_delete_desc)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        VehicleFormDialog(
            initial = editing,
            onDismiss = { showForm = false },
            onSave = { vehicle ->
                if (editing == null) viewModel.addVehicle(vehicle) else viewModel.updateVehicle(vehicle)
                onMessage(if (editing == null) addedMessage else updatedMessage)
                showForm = false
            }
        )
    }

    // Deleting is permanent, so it only happens after the user confirms here.
    vehicleToDelete?.let { vehicle ->
        val deletedMessage = stringResource(R.string.vehicle_deleted, vehicle.name)
        AlertDialog(
            onDismissRequest = { vehicleToDelete = null },
            title = { Text(stringResource(R.string.vehicle_delete_title)) },
            text = { Text(stringResource(R.string.vehicle_delete_body, vehicle.name)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteVehicle(vehicle)
                    onMessage(deletedMessage)
                    vehicleToDelete = null
                }) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { vehicleToDelete = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

/*
 * The database always stores the fuel type as an English word (Petrol, Diesel, Hybrid),
 * so saved data does not depend on the phone's language. This turns that stored word
 * into the text for the current language, only for display.
 */
@Composable
private fun fuelLabel(fuel: String): String = when (fuel) {
    "Petrol" -> stringResource(R.string.fuel_petrol)
    "Diesel" -> stringResource(R.string.fuel_diesel)
    "Hybrid" -> stringResource(R.string.fuel_hybrid)
    else -> fuel
}

/* Each fuel type gets its own tint from the theme, so the pills are easy to tell apart. */
@Composable
private fun fuelPillColor(fuel: String): Color = when (fuel) {
    "Diesel" -> MaterialTheme.colorScheme.secondaryContainer
    "Hybrid" -> MaterialTheme.colorScheme.primaryContainer
    else -> MaterialTheme.colorScheme.tertiaryContainer
}

/*
 * The add and edit form. When initial is null the fields start empty (a new
 * vehicle), otherwise they start filled with that vehicle's values. Save stays
 * disabled until every field is valid, and an invalid field turns red.
 */
@Composable
private fun VehicleFormDialog(
    initial: Vehicle?,
    onSave: (Vehicle) -> Unit,
    onDismiss: () -> Unit
) {
    // These are the stored values, so they stay in English. Only the display is translated.
    val fuelTypes = listOf("Petrol", "Diesel", "Hybrid")
    // Suggested CO2 per litre for each fuel. The user can still change the number.
    val suggestedCo2 = mapOf("Petrol" to "2.31", "Diesel" to "2.68", "Hybrid" to "2.31")

    var name by remember { mutableStateOf(initial?.name ?: "") }
    var fuel by remember { mutableStateOf(initial?.fuelType ?: "Petrol") }
    var baseline by remember { mutableStateOf(initial?.baselineLitresPer100Km?.toString() ?: "") }
    var co2 by remember {
        mutableStateOf(initial?.co2KgPerLitre?.toString() ?: suggestedCo2.getValue("Petrol"))
    }
    var fuelMenuOpen by remember { mutableStateOf(false) }

    // Turn the typed text into numbers. A comma is accepted as a decimal point.
    val baselineValue = baseline.replace(',', '.').toDoubleOrNull()
    val co2Value = co2.replace(',', '.').toDoubleOrNull()

    val nameValid = name.isNotBlank()
    val baselineValid = baselineValue != null && baselineValue > 0 && baselineValue <= 50
    val co2Valid = co2Value != null && co2Value >= 0 && co2Value <= 5

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (initial == null) R.string.vehicles_add else R.string.vehicle_edit
                )
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    // Limit the name to 30 characters, the same idea as the Settings name.
                    onValueChange = { if (it.length <= 30) name = it },
                    label = { Text(stringResource(R.string.form_name)) },
                    singleLine = true,
                    supportingText = { Text("${name.length}/30") },
                    modifier = Modifier.fillMaxWidth()
                )

                Box {
                    OutlinedButton(
                        onClick = { fuelMenuOpen = true },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(stringResource(R.string.form_fuel, fuelLabel(fuel))) }
                    DropdownMenu(
                        expanded = fuelMenuOpen,
                        onDismissRequest = { fuelMenuOpen = false }
                    ) {
                        fuelTypes.forEach { type ->
                            DropdownMenuItem(
                                text = { Text(fuelLabel(type)) },
                                onClick = {
                                    fuel = type
                                    // Only suggest a CO2 figure for a new vehicle, so editing
                                    // never overwrites a value the user chose.
                                    if (initial == null) co2 = suggestedCo2.getValue(type)
                                    fuelMenuOpen = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = baseline,
                    onValueChange = { baseline = it },
                    label = { Text(stringResource(R.string.form_baseline)) },
                    singleLine = true,
                    isError = baseline.isNotEmpty() && !baselineValid,
                    supportingText = { Text(stringResource(R.string.form_baseline_hint)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = co2,
                    onValueChange = { co2 = it },
                    label = { Text(stringResource(R.string.form_co2)) },
                    singleLine = true,
                    isError = co2.isNotEmpty() && !co2Valid,
                    supportingText = { Text(stringResource(R.string.form_co2_hint)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = nameValid && baselineValid && co2Valid,
                onClick = {
                    onSave(
                        Vehicle(
                            // Keeping the old id makes Room update that row instead of adding one.
                            id = initial?.id ?: 0,
                            name = name.trim(),
                            fuelType = fuel,
                            baselineLitresPer100Km = baselineValue ?: 0.0,
                            co2KgPerLitre = co2Value ?: 0.0
                        )
                    )
                }
            ) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}