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
 This is the app's database. It stores two tables: vehicles and trips, each
 matching a data class (Vehicle and Trip). I moved it from version 1 to version 2
 when I added the trips table, and MIGRATION_1_2 creates that table the first time
 the new version opens on a phone, so vehicles saved earlier are not lost.
 AppDatabase uses a singleton, so the whole app shares one database instead of
 opening a new one on every screen. It also uses the bundled SQLite driver, which
 means it behaves the same on every phone.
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