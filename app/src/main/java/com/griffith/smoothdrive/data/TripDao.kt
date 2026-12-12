package com.griffith.smoothdrive.data

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow

/*
 * The database operations for trips, following the same pattern as VehicleDao.
 * This is only an interface: Room writes the code behind it, so the app never
 * runs SQL by hand except for the one query below. getAll returns a Flow, which
 * means a screen that collects it updates by itself whenever a trip is added or
 * deleted. The insert, update and delete functions are suspend functions, so they
 * run in the background and never freeze the screen. Insert also returns the new
 * trip's id, which the app can use later if it needs to find that trip again.
 */
@Dao
interface TripDao {
    // Newest first. As a Flow, the screen update automatically when a trip is added.
    @Query("SELECT * FROM trips ORDER BY startedAt DESC")
    fun getAll(): Flow<List<Trip>>
    // Finds one trip by its id. The :id is a parameter, so typed text can never change the SQL.
    @Query("SELECT * FROM trips WHERE id = :id")
    suspend fun getById(id: Int): Trip?

    @Insert
    suspend fun insert(trip: Trip): Long

    @Update
    suspend fun update(trip: Trip)

    @Delete
    suspend fun delete(trip: Trip)
}