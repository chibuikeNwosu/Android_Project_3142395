package com.griffith.smoothdrive.data

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/* Converts a database Trip into the TripSummary shape that weeklyStatsOf already understands. */
fun Trip.toSummary(): TripSummary = TripSummary(
    id = id,
    title = title,
    date = SimpleDateFormat("d MMM yyyy, HH:mm", Locale.getDefault()).format(Date(startedAt)),
    distanceKm = distanceKm,
    harshEvents = harshEvents
)

/*
 * Weekly stats from real trips. Only trips from the last 7 days count,
 * so the Dashboard really shows "this week".
 */
fun weeklyStatsFromTrips(
    trips: List<Trip>,
    nowMillis: Long = System.currentTimeMillis()
): WeeklyStats {
    val weekAgo = nowMillis - 7L * 24 * 60 * 60 * 1000
    return weeklyStatsOf(trips.filter { it.startedAt >= weekAgo }.map { it.toSummary() })
}