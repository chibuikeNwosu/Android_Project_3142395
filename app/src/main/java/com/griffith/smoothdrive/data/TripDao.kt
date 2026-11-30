package com.griffith.smoothdrive.data

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow

/* The database operations for trips. Same pattern as VehicleDao. */
@Dao
interface TripDao {
    // Newest first. As a Flow, screens update automatically when a trip is added.
    @Query("SELECT * FROM trips ORDER BY startedAt DESC")
    fun getAll(): Flow<List<Trip>>

    @Insert
    suspend fun insert(trip: Trip): Long

    @Update
    suspend fun update(trip: Trip)

    @Delete
    suspend fun delete(trip: Trip)
}