package com.griffith.smoothdrive.data

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow

/*
 * The database operations for vehicles. This is only an interface: Room writes the
 * code behind it, so the one query below is the only SQL in the file. getAll
 * returns the vehicles in alphabetical order as a Flow, so the Vehicles screen
 * updates by itself whenever one is added, changed or deleted. The insert, update
 * and delete functions are suspend functions, so they run in the background and
 * never freeze the screen. TripDao follows the same pattern for trips.
 */
@Dao
interface VehicleDao {

    @Query("SELECT * FROM vehicles ORDER BY name")
    fun getAll(): Flow<List<Vehicle>>

    @Insert
    suspend fun insert(vehicle: Vehicle)

    @Update
    suspend fun update(vehicle: Vehicle)

    @Delete
    suspend fun delete(vehicle: Vehicle)

}