package com.griffith.smoothdrive.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.util.Patterns
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.griffith.smoothdrive.data.SettingsStore
import com.griffith.smoothdrive.ui.components.ScreenHeader

// Where feedback emails are sent. Change this one line to use a different address.
private const val FEEDBACK_EMAIL = "feedback@smoothdrive.example"

/*
 * The Settings screen. It is a form for the business name, owner email, units and the
 * harsh event threshold. Edits are held in state and only written to storage when Save
 * is pressed. At the bottom, a feedback button opens the user's email app with the
 * address and subject already filled in. onMessage asks the main screen to show a
 * snackbar, so Settings reports its outcomes the same way as every other screen.
 */
@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    onMessage: (String) -> Unit = {}
) {
    val context = LocalContext.current
    // One store for the life of this screen.
    val store = remember { SettingsStore(context) }
    // The current form values. Changing this state makes Compose redraw the screen.
    var settings by remember { mutableStateOf(store.load()) }
    // Input validation: an empty email is allowed, a filled one must look like an email.
    val emailValid = settings.ownerEmail.isBlank() ||
            Patterns.EMAIL_ADDRESS.matcher(settings.ownerEmail).matches()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ScreenHeader("Settings", "Make SmoothDrive work for your business.")

        OutlinedTextField(
            value = settings.businessName,
            // Only accepts up to 40 characters so the input cannot grow without a limit.
            onValueChange = {
                if (it.length <= 40) settings = settings.copy(businessName = it)
            },
            label = { Text("Business name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = settings.ownerEmail,
            onValueChange = { settings = settings.copy(ownerEmail = it) },
            label = { Text("Owner email") },
            singleLine = true,
            isError = !emailValid,
            supportingText = { if (!emailValid) Text("Enter a valid email address") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Use miles instead of kilometres")
            Switch(
                checked = settings.useMiles,
                onCheckedChange = { settings = settings.copy(useMiles = it) }
            )
        }

        Column {
            Text("Harsh event threshold: ${"%.1f".format(settings.sensitivity)} m/s²")
            Slider(
                value = settings.sensitivity,
                onValueChange = { settings = settings.copy(sensitivity = it) },
                valueRange = 1.0f..2.5f
            )
            Text(
                "Lower values detect more events",
                style = MaterialTheme.typography.bodySmall
            )
        }

        Button(
            enabled = emailValid,
            onClick = {
                store.save(settings)
                onMessage("Settings saved")
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Save") }

        // An implicit intent: we describe what we want (send an email) and Android
        // picks an app that can do it. "mailto:" limits the choice to email apps.
        OutlinedButton(
            onClick = {
                val intent = Intent(Intent.ACTION_SENDTO).apply {
                    data = Uri.parse("mailto:")
                    putExtra(Intent.EXTRA_EMAIL, arrayOf(FEEDBACK_EMAIL))
                    putExtra(Intent.EXTRA_SUBJECT, "SmoothDrive feedback")
                }
                // If the device has no email app, startActivity throws. We catch it and
                // tell the user instead of letting the app crash.
                try {
                    context.startActivity(intent)
                } catch (e: ActivityNotFoundException) {
                    onMessage("No email app found on this device")
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Send feedback") }
    }
}