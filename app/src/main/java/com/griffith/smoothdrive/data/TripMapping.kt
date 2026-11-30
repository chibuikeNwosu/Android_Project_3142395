package com.griffith.smoothdrive.data

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/*
 * Converts a Trip from the database into a TripSummary, the shape that the
 * weekly stats code already understands. I did this so I could reuse the Milestone 1
 * calculation instead of writing it a second time. The main difference is the date:
 * a Trip stores its start time as a number, so this turns it into readable text
 * such as "29 Nov 2026, 22:40". The other fields are copied across unchanged.
 */
fun Trip.toSummary(): TripSummary = TripSummary(
    id = id,
    title = title,
    date = SimpleDateFormat("d MMM yyyy, HH:mm", Locale.getDefault()).format(Date(startedAt)),
    distanceKm = distanceKm,
    harshEvents = harshEvents
)

fun weeklyStatsFromTrips(
    trips: List<Trip>,
    nowMillis: Long = System.currentTimeMillis()
): WeeklyStats {
    val weekAgo = nowMillis - 7L * 24 * 60 * 60 * 1000
    return weeklyStatsOf(trips.filter { it.startedAt >= weekAgo }.map { it.toSummary() })
}