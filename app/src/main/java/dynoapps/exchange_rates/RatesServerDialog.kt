package dynoapps.exchange_rates

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dynoapps.exchange_rates.api.RatesServerClient
import dynoapps.exchange_rates.ui.compose.RatesTheme

/**
 * Sets the address of the rates server, where the app gets all its rates. Only in debug builds,
 * e.g. to try a server running on this computer. OK saves it and is disabled while the address is
 * invalid; Default puts back [defaultUrl].
 */
@Composable
fun RatesServerDialog(
    currentUrl: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
    defaultUrl: String = BuildConfig.RATES_SERVER_URL,
) {
    var url by rememberSaveable { mutableStateOf(currentUrl) }
    val urlValid = RatesServerClient.isValidBaseUrl(url)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.rates_server)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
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
                    isError = !urlValid,
                    supportingText = if (urlValid) null else {
                        { Text(stringResource(R.string.rates_server_url_invalid)) }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
                    modifier = Modifier.fillMaxWidth(),
                )
                TextButton(onClick = { url = defaultUrl }, enabled = url != defaultUrl) {
                    Text(stringResource(R.string.rates_server_default))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(url.trim()); onDismiss() }, enabled = urlValid) {
                Text(stringResource(R.string.ok))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.dismiss)) } },
    )
}

@Preview
@Composable
private fun RatesServerDialogPreview() = RatesTheme {
    RatesServerDialog(currentUrl = "http://10.0.2.2:8080/", onSave = {}, onDismiss = {}, defaultUrl = "https://rates.example.com/")
}
