package com.griffith.smoothdrive.data


import androidx.room3.Entity
import androidx.room3.PrimaryKey

/*
 * One recorded trip. Room turns each Trip into a row in the "trips" table.
 * vehicleId is 0 when no vehicle was chosen.
 */
@Entity(tableName = "trips")
data class Trip(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val vehicleId: Int,
    val title: String,
    val startedAt: Long,          // start time in milliseconds since 1970
    val durationSeconds: Int,
    val distanceKm: Double,
    val harshEvents: Int,
    val note: String = ""
)