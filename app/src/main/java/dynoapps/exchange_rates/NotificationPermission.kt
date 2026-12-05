package dynoapps.exchange_rates

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.content.ContextCompat
import dynoapps.exchange_rates.ui.compose.RatesTheme
import dynoapps.exchange_rates.ui.compose.showComposeDialog

/**
 * Asks for the notification permission that alarms need, when the user saves an alarm:
 * - already granted: nothing to do;
 * - denied before, and Android allows asking again: explain why first, then ask;
 * - otherwise ask, and if Android won't ask any more (denied for good), offer the app's
 *   notification settings instead.
 *
 * Create it while the [activity] is being constructed, since it registers a result launcher.
 */
class NotificationPermission(private val activity: BaseActivity) {

    private val launcher = activity.registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted && !activity.shouldShowRequestPermissionRationale(PERMISSION)) showSettingsDialog()
    }

    fun request() {
        when {
            ContextCompat.checkSelfPermission(activity, PERMISSION) == PackageManager.PERMISSION_GRANTED -> Unit
            activity.shouldShowRequestPermissionRationale(PERMISSION) -> showRationaleDialog()
            else -> launcher.launch(PERMISSION)
        }
    }

    private fun showRationaleDialog() {
        activity.showComposeDialog(activity.themeMode) { dismiss ->
            NotificationPermissionDialog(
                text = stringResource(R.string.notification_permission_rationale),
                confirmText = stringResource(R.string.continue_text),
                onConfirm = {
                    dismiss()
                    launcher.launch(PERMISSION)
                },
                onDismiss = dismiss,
            )
        }
    }

    private fun showSettingsDialog() {
        activity.showComposeDialog(activity.themeMode) { dismiss ->
            NotificationPermissionDialog(
                text = stringResource(R.string.notification_permission_settings),
                confirmText = stringResource(R.string.open_settings),
                onConfirm = {
                    dismiss()
                    activity.startActivity(
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, activity.packageName),
                    )
                },
                onDismiss = dismiss,
            )
        }
    }

    private companion object {
        const val PERMISSION = Manifest.permission.POST_NOTIFICATIONS
    }
}

/** Why alarms need notifications, with [confirmText] to act on it and "Not now". */
@Composable
private fun NotificationPermissionDialog(text: String, confirmText: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.notification_permission_title)) },
        text = { Text(text) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirmText) } },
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
