package com.griffith.smoothdrive.data


import androidx.room3.Entity
import androidx.room3.PrimaryKey

/*
 * One recorded trip. Room turns each Trip into a row in the "trips" table, so
 * every field here becomes a column. The id is generated automatically, so each
 * trip gets its own number when it is saved. vehicleId says which vehicle was
 * driven and is 0 when no vehicle was chosen. The start time is stored as a Long
 * (milliseconds), because the database has no date type, and the screens turn it
 * into readable text. The note is optional and defaults to empty, because the app
 * does not let the user write one yet.
 */
@Entity(tableName = "trips")
data class Trip(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val vehicleId: Int,
    val title: String,
    val startedAt: Long,
    val durationSeconds: Int,
    val distanceKm: Double,
    val harshEvents: Int,
    val note: String = ""
)