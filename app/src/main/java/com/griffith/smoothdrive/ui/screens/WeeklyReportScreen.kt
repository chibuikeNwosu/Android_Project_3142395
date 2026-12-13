package com.griffith.smoothdrive.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.viewmodel.compose.viewModel
import com.griffith.smoothdrive.R
import com.griffith.smoothdrive.data.weeklyStatsFromTrips
import com.griffith.smoothdrive.ui.components.ScreenHeader
import com.griffith.smoothdrive.ui.components.WeeklySummaryCard
import com.griffith.smoothdrive.viewmodel.TripsViewModel

// The page the tips button opens in the browser.
private const val TIPS_URL = "https://www.seai.ie/about/tools/energyacademy"

/*
 * The Weekly Report screen. It shows the same summary card as the Dashboard, worked
 * out from the saved trips. Share report sends the numbers as plain text to any app
 * the user picks (an implicit intent with a chooser). The tips button opens a page of
 * eco-driving advice in the browser (another implicit intent). If no app can handle
 * a request, the screen shows a snackbar instead of crashing.
 */
@Composable
fun WeeklyReportScreen(
    modifier: Modifier = Modifier,
    onMessage: (String) -> Unit = {}
) {
    val context = LocalContext.current

    val tripsViewModel: TripsViewModel = viewModel()
    val trips by tripsViewModel.trips.collectAsState()

    val stats = weeklyStatsFromTrips(trips)
    // The report text follows the phone's language, with the numbers filled in.
    val reportText = stringResource(
        R.string.report_text,
        stats.trips.toString(),
        "%.1f".format(stats.distanceKm),
        stats.harshEvents.toString(),
        "%.1f".format(stats.eventsPer100Km)
    )
    val shareTitle = stringResource(R.string.report_share)
    val noBrowserMessage = stringResource(R.string.report_no_browser)

    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ScreenHeader(
            stringResource(R.string.dashboard_report),
            stringResource(R.string.report_subtitle)
        )
        WeeklySummaryCard(stats)

        Button(
            onClick = {
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, reportText)
                }
                // The chooser lets the user pick which app receives the report.
                context.startActivity(Intent.createChooser(send, shareTitle))
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text(stringResource(R.string.report_share)) }

        OutlinedButton(
            onClick = {
                try {
                    context.startActivity(Intent(Intent.ACTION_VIEW, TIPS_URL.toUri()))
                } catch (e: ActivityNotFoundException) {
                    onMessage(noBrowserMessage)
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text(stringResource(R.string.report_tips)) }
    }
}