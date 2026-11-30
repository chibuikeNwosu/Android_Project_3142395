package com.griffith.smoothdrive.data

import androidx.room3.Entity
import androidx.room3.PrimaryKey

/*
 * One vehicle in the business's fleet. Room turns this class into a table called
 * "vehicles", and each field becomes a column. The id is generated automatically,
 * so every vehicle gets its own number when it is saved. The baseline is how many
 * litres the vehicle normally uses per 100 km, and the CO2 figure is how much
 * carbon one litre of its fuel produces. Together they let the app estimate fuel
 * use and emissions for a trip, which is the main thing a business owner wants
 * from the report. Trip stores the vehicle's id to say which one was driven.
 */
@Entity(tableName = "vehicles")
data class Vehicle(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val fuelType: String,
    val baselineLitresPer100Km: Double,
    val co2KgPerLitre: Double
)