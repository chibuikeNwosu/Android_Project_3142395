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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.griffith.smoothdrive.R
import com.griffith.smoothdrive.data.SettingsStore
import com.griffith.smoothdrive.ui.components.ScreenHeader

// Where feedback emails are sent. Change this one line to use a different address.
private const val FEEDBACK_EMAIL = "feedback@smoothdrive.example"

/*
 * The Settings screen. It is a form for the business name, owner email, units and the
 * harsh event threshold. Edits are held in state and only written to storage when Save
 * is pressed. At the bottom, a feedback button opens the user's email app with the
 * address and subject already filled in. All visible text comes from string resources,
 * so the screen follows the phone's language. onMessage asks the main screen to show a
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

    // stringResource only works while drawing, not inside a click handler. So the
    // texts that a click needs are looked up here first and used later.
    val savedMessage = stringResource(R.string.settings_saved)
    val noEmailMessage = stringResource(R.string.settings_no_email)
    val feedbackSubject = stringResource(R.string.feedback_subject)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ScreenHeader(
            stringResource(R.string.settings_title),
            stringResource(R.string.settings_subtitle)
        )

        OutlinedTextField(
            value = settings.businessName,
            // Only accepts up to 40 characters so the input cannot grow without a limit.
            onValueChange = {
                if (it.length <= 40) settings = settings.copy(businessName = it)
            },
            label = { Text(stringResource(R.string.settings_business_name)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = settings.ownerEmail,
            onValueChange = { settings = settings.copy(ownerEmail = it) },
            label = { Text(stringResource(R.string.settings_owner_email)) },
            singleLine = true,
            isError = !emailValid,
            supportingText = {
                if (!emailValid) Text(stringResource(R.string.settings_email_error))
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stringResource(R.string.settings_use_miles))
            Switch(
                checked = settings.useMiles,
                onCheckedChange = { settings = settings.copy(useMiles = it) }
            )
        }

        Column {
            // The number is passed in and fills the %1$s placeholder in the string.
            Text(
                stringResource(
                    R.string.settings_threshold,
                    "%.1f".format(settings.sensitivity)
                )
            )
            Slider(
                value = settings.sensitivity,
                onValueChange = { settings = settings.copy(sensitivity = it) },
                valueRange = 1.0f..2.5f
            )
            Text(
                stringResource(R.string.settings_threshold_hint),
                style = MaterialTheme.typography.bodySmall
            )
        }

        Button(
            enabled = emailValid,
            onClick = {
                store.save(settings)
                onMessage(savedMessage)
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text(stringResource(R.string.settings_save)) }

        // An implicit intent: we describe what we want (send an email) and Android
        // picks an app that can do it. "mailto:" limits the choice to email apps.
        OutlinedButton(
            onClick = {
                val intent = Intent(Intent.ACTION_SENDTO).apply {
                    data = Uri.parse("mailto:")
                    putExtra(Intent.EXTRA_EMAIL, arrayOf(FEEDBACK_EMAIL))
                    putExtra(Intent.EXTRA_SUBJECT, feedbackSubject)
                }
                // If the device has no email app, startActivity throws. We catch it and
                // tell the user instead of letting the app crash.
                try {
                    context.startActivity(intent)
                } catch (e: ActivityNotFoundException) {
                    onMessage(noEmailMessage)
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text(stringResource(R.string.settings_feedback)) }
    }
}