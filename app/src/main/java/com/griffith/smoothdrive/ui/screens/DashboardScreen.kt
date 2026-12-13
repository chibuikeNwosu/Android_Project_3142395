package com.griffith.smoothdrive.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.griffith.smoothdrive.R
import com.griffith.smoothdrive.data.SettingsStore
import com.griffith.smoothdrive.data.weeklyStatsFromTrips
import com.griffith.smoothdrive.ui.components.HeroCard
import com.griffith.smoothdrive.ui.components.ScreenHeader
import com.griffith.smoothdrive.viewmodel.TripsViewModel

/*
 * The Home screen, and the first thing the user sees. Under the title it greets the
 * business by the name saved in Settings (or shows the tagline if no name is saved).
 * The hero card shows this week's smoothness score, trips, distance and harsh events,
 * worked out from the trips saved in the database. Because the trips come from
 * TripsViewModel as state, the card updates by itself when a trip is added or deleted.
 * The card fades and slides in when the screen opens. The two buttons do not navigate
 * on their own: they call onStartTrip and onOpenReport, which the navigation graph
 * passes in, so this screen never needs to know where they lead. The screen scrolls,
 * so every button stays reachable on short phones. All visible text comes from string
 * resources.
 */
@Composable
fun DashboardScreen(
    onStartTrip: () -> Unit,
    onOpenReport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val tripsViewModel: TripsViewModel = viewModel()
    val trips by tripsViewModel.trips.collectAsState()

    // The business name from Settings. It is read each time this screen is shown, so a
    // name saved in Settings appears as soon as the user comes back here.
    val businessName = remember { SettingsStore(context).load().businessName }

    // Starts false and flips to true once, which triggers the card's entrance animation.
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }

    val stats = weeklyStatsFromTrips(trips)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ScreenHeader(
            stringResource(R.string.app_name),
            if (businessName.isBlank()) {
                stringResource(R.string.dashboard_tagline)
            } else {
                stringResource(R.string.dashboard_welcome, businessName)
            }
        )

        AnimatedVisibility(
            visible = shown,
            modifier = Modifier.fillMaxWidth(),
            enter = fadeIn(tween(700)) + slideInVertically(tween(700)) { it / 4 }
        ) {
            HeroCard(
                tripCount = stats.trips,
                distanceKm = stats.distanceKm,
                harshEvents = stats.harshEvents,
                eventsPer100Km = stats.eventsPer100Km
            )
        }

        Button(onClick = onStartTrip, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.dashboard_start))
        }
        OutlinedButton(onClick = onOpenReport, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.dashboard_report))
        }
    }
}