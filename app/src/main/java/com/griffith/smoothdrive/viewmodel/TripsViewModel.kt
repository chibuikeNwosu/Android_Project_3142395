package com.griffith.smoothdrive.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.griffith.smoothdrive.data.AppDatabase
import com.griffith.smoothdrive.data.Trip
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/*
 * Sits between the screens and the trips table, the same pattern as VehiclesViewModel.
 * Screens read `trips` and call the functions; they never touch the database directly.
 */
class TripsViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = AppDatabase.get(application).tripDao()

    // Turns the database Flow into state a screen can collect. The 5 second delay
    // keeps it alive across a screen rotation instead of re-querying.
    val trips: StateFlow<List<Trip>> = dao.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // viewModelScope.launch runs the suspend database call off the main thread.
    fun addTrip(trip: Trip) {
        viewModelScope.launch { dao.insert(trip) }
    }

    fun updateTrip(trip: Trip) {
        viewModelScope.launch { dao.update(trip) }
    }

    fun deleteTrip(trip: Trip) {
        viewModelScope.launch { dao.delete(trip) }
    }
}