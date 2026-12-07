package dynoapps.exchange_rates

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dynoapps.exchange_rates.api.RatesServerClient
import dynoapps.exchange_rates.settings.RatesServerSetting
import dynoapps.exchange_rates.ui.compose.RatesTheme

/**
 * Lets the user get the rates from the rates server instead of each source's site, and set the
 * server's address. OK saves both, and is disabled while the switch is on with an invalid address.
 */
@Composable
fun RatesServerDialog(current: RatesServerSetting, onSave: (RatesServerSetting) -> Unit, onDismiss: () -> Unit) {
    var enabled by rememberSaveable { mutableStateOf(current.enabled) }
    var url by rememberSaveable { mutableStateOf(current.url) }
    val urlValid = RatesServerClient.isValidBaseUrl(url)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.rates_server)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .toggleable(value = enabled, role = Role.Switch, onValueChange = { enabled = it }),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.rates_server_use), Modifier.weight(1f))
                    Spacer(Modifier.width(12.dp))
                    Switch(checked = enabled, onCheckedChange = null)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.rates_server_summary),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text(stringResource(R.string.rates_server_url)) },
                    placeholder = { Text("https://") },
                    singleLine = true,
                    enabled = enabled,
                    isError = enabled && !urlValid,
                    supportingText = if (enabled && !urlValid) {
                        { Text(stringResource(R.string.rates_server_url_invalid)) }
                    } else {
                        null
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(RatesServerSetting(enabled, url.trim())); onDismiss() },
                enabled = !enabled || urlValid,
            ) { Text(stringResource(R.string.ok)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.dismiss)) } },
    )
}

@Preview
@Composable
private fun RatesServerDialogPreview() = RatesTheme {
    RatesServerDialog(RatesServerSetting(enabled = true, url = "http://10.0.2.2:8080/"), onSave = {}, onDismiss = {})
}
