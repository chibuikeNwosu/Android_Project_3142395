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
 * This class sits between the screens and the trips table. Screens read the list of trips from
 * here and call its functions to add, update or delete one, so they never touch the
 * database directly. It is a ViewModel, which means it survives things like screen
 * rotation and keeps the data ready instead of loading it again. It follows the same
 * pattern as VehiclesViewModel, so the two are easy to read side by side.
 */
class TripsViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = AppDatabase.get(application).tripDao()

    // Turns the database Flow into a StateFlow that screens can collect. It starts
    // with an empty list and fills in as soon as the database answers. The 5 second
    // delay keeps it running through a screen rotation, so it does not query again.
    val trips: StateFlow<List<Trip>> = dao.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Each function below runs in viewModelScope, a background scope that is cancelled
    // when the ViewModel is cleared. The database call never blocks the screen
    // (lecture 10), and the list updates by itself once the change is saved.
    fun addTrip(trip: Trip) {
        viewModelScope.launch { dao.insert(trip) }
    }

    fun updateTrip(trip: Trip) {
        viewModelScope.launch { dao.update(trip) }
    }

    fun deleteTrip(trip: Trip) {
        viewModelScope.launch { dao.delete(trip) }

    }
    // Loads one trip for the detail screen. It is a suspend function, so the database
    // read happens off the main thread.
    suspend fun getTrip(id: Int): Trip? = dao.getById(id)
}