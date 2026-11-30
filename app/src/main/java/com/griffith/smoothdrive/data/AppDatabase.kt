package com.griffith.smoothdrive.data

import android.content.Context
import androidx.room3.Database
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL

/*
 Version 1 -> 2: adds the trips table. A migration runs once on a phone that
 already has the old database, so existing vehicles are kept.
*/
val MIGRATION_1_2 = object : Migration(1, 2) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `trips` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`vehicleId` INTEGER NOT NULL, " +
                    "`title` TEXT NOT NULL, " +
                    "`startedAt` INTEGER NOT NULL, " +
                    "`durationSeconds` INTEGER NOT NULL, " +
                    "`distanceKm` REAL NOT NULL, " +
                    "`harshEvents` INTEGER NOT NULL, " +
                    "`note` TEXT NOT NULL)"
        )
    }
}

@Database(entities = [Vehicle::class, Trip::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {

    abstract fun vehicleDao(): VehicleDao
    abstract fun tripDao(): TripDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder<AppDatabase>(
                    context = context.applicationContext,
                    name = context.applicationContext
                        .getDatabasePath("smoothdrive.db").absolutePath
                )
                    .setDriver(BundledSQLiteDriver())
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }
    }
}