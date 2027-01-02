package com.dynoapps.currencies

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.content.ContextCompat
import com.dynoapps.currencies.ui.compose.RatesTheme

/**
 * Asks for the notification permission that alarms need, when the user saves an alarm:
 * - already granted: nothing to do;
 * - denied before, and Android allows asking again: explain why first, then ask;
 * - otherwise ask, and if Android won't ask any more (denied for good), offer the app's
 *   notification settings instead.
 *
 * Create it while the [activity] is being constructed, since it registers a result launcher, and
 * show its [prompt] with [NotificationPermissionPrompt].
 */
class NotificationPermission(private val activity: ComponentActivity) {

    /** A dialog to show before or instead of the system request. */
    enum class Prompt { Rationale, Settings }

    /** The dialog to show, if any. */
    var prompt by mutableStateOf<Prompt?>(null)
        private set

    private val launcher = activity.registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted && !activity.shouldShowRequestPermissionRationale(PERMISSION)) prompt = Prompt.Settings
    }

    fun request() {
        when {
            ContextCompat.checkSelfPermission(activity, PERMISSION) == PackageManager.PERMISSION_GRANTED -> Unit
            activity.shouldShowRequestPermissionRationale(PERMISSION) -> prompt = Prompt.Rationale
            else -> launcher.launch(PERMISSION)
        }
    }

    fun onPromptConfirmed() {
        when (prompt) {
            Prompt.Rationale -> launcher.launch(PERMISSION)
            Prompt.Settings -> openSettings()
            null -> Unit
        }
        prompt = null
    }

    fun onPromptDismissed() {
        prompt = null
    }

    /** Opens the app's notification settings. */
    fun openSettings() {
        activity.startActivity(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, activity.packageName),
        )
    }

    private companion object {
        const val PERMISSION = Manifest.permission.POST_NOTIFICATIONS
    }
}

/** Shows [permission]'s prompt, if it has one. */
@Composable
fun NotificationPermissionPrompt(permission: NotificationPermission) {
    val prompt = permission.prompt ?: return
    NotificationPermissionDialog(
        text = stringResource(
            when (prompt) {
                NotificationPermission.Prompt.Rationale -> R.string.notification_permission_rationale
                NotificationPermission.Prompt.Settings -> R.string.notification_permission_settings
            },
        ),
        confirmText = stringResource(
            when (prompt) {
                NotificationPermission.Prompt.Rationale -> R.string.continue_text
                NotificationPermission.Prompt.Settings -> R.string.open_settings
            },
        ),
        onConfirm = permission::onPromptConfirmed,
        onDismiss = permission::onPromptDismissed,
    )
}

/** Why alarms need notifications, with [confirmText] to act on it and "Not now". */
@Composable
private fun NotificationPermissionDialog(text: String, confirmText: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.notification_permission_title)) },
        text = { Text(text) },
        confirmButton = { Button(onClick = onConfirm) { Text(confirmText) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.not_now)) } },
    )
}

@Preview
@Composable
private fun NotificationPermissionDialogPreview() = RatesTheme {
    NotificationPermissionDialog(
        text = "Instant Currencies notifies you when a rate crosses one of your alarms.",
        confirmText = "Continue",
        onConfirm = {},
        onDismiss = {},
    )
}
