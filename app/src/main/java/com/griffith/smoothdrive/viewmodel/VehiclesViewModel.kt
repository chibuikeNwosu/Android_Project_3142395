package com.griffith.smoothdrive.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.griffith.smoothdrive.data.AppDatabase
import com.griffith.smoothdrive.data.Vehicle
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/*
 * This class sits between the screens and the vehicles table. The Vehicles screen and the Live
 * Trip vehicle picker both read the list from here and call its functions to add,
 * update or delete a vehicle, so neither touches the database directly. It is a
 * ViewModel, so it survives screen rotation and keeps the data ready instead of
 * loading it again. TripsViewModel follows the same pattern for trips.
 */
class VehiclesViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = AppDatabase.get(application).vehicleDao()

    // Turns the database Flow into a StateFlow that screens can collect. It starts
    // empty and fills in as soon as the database answers, in alphabetical order. The
    // 5 second delay keeps it running through a screen rotation, so it does not query
    // again.
    val vehicles: StateFlow<List<Vehicle>> = dao.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Each function below runs in viewModelScope, a background scope that is cancelled
    // when the ViewModel is cleared. The database call never blocks the screen
    // (lecture 10), and the list updates by itself once the change is saved.
    fun addVehicle(vehicle: Vehicle) {
        viewModelScope.launch { dao.insert(vehicle) }
    }

    fun updateVehicle(vehicle: Vehicle) {
        viewModelScope.launch { dao.update(vehicle) }
    }

    fun deleteVehicle(vehicle: Vehicle) {
        viewModelScope.launch { dao.delete(vehicle) }
    }
}