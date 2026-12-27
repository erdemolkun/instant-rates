package dynoapps.exchange_rates

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dynoapps.exchange_rates.model.rates.RateType
import dynoapps.exchange_rates.ui.compose.RatesTheme
import dynoapps.exchange_rates.ui.resources.*
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** The bottom sheet with the chart screens and other destinations, opened fully expanded. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NavigationBottomSheet(
    appName: String,
    version: String,
    onChartSelected: (rateType: RateType) -> Unit,
    onAlarmsSelected: () -> Unit,
    onThemeSelected: () -> Unit,
    onAboutSelected: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    val scope = rememberCoroutineScope()
    // Navigate right away and close the sheet with its hide animation.
    val navigate: (() -> Unit) -> Unit = { action ->
        action()
        scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
    }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        NavigationSheetContent(
            appName = appName,
            version = version,
            onChartSelected = { rateType -> navigate { onChartSelected(rateType) } },
            onAlarmsSelected = { navigate(onAlarmsSelected) },
            onThemeSelected = { navigate(onThemeSelected) },
            onAboutSelected = { navigate(onAboutSelected) },
        )
    }
}

@Composable
private fun NavigationSheetContent(
    appName: String,
    version: String,
    onChartSelected: (rateType: RateType) -> Unit,
    onAlarmsSelected: () -> Unit,
    onThemeSelected: () -> Unit,
    onAboutSelected: () -> Unit,
) {
    Column(Modifier.verticalScroll(rememberScrollState())) {
        Row(
            modifier = Modifier.padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(Res.drawable.ic_logo),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(44.dp),
            )
            Spacer(Modifier.width(8.dp))
            Column {
                Text(
                    text = appName,
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    color = MaterialTheme.colorScheme.secondary,
                )
                Text(
                    text = stringResource(Res.string.version_placeholder, version),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
        }
        SectionTitle(stringResource(Res.string.graph_types))
        NavigationGroup(
            NavigationItem(Res.drawable.ic_dollar, "USD") { onChartSelected(RateType.USD) },
            NavigationItem(Res.drawable.ic_euro, "EURO") { onChartSelected(RateType.EUR) },
            NavigationItem(Res.drawable.ic_euro_dollar, "EURO / USD") { onChartSelected(RateType.EUR_USD) },
            NavigationItem(Res.drawable.ic_gold, "ONS") { onChartSelected(RateType.ONS) },
        )

        SectionTitle(stringResource(Res.string.others))
        NavigationGroup(
            NavigationItem(Res.drawable.ic_alarm, stringResource(Res.string.alarms), onAlarmsSelected),
            NavigationItem(Res.drawable.ic_theme, stringResource(Res.string.theme), onThemeSelected),
            NavigationItem(Res.drawable.ic_info, stringResource(Res.string.about), onAboutSelected),
        )
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmallEmphasized,
        modifier = Modifier.padding(start = 24.dp, top = 16.dp, bottom = 8.dp),
    )
}

private class NavigationItem(val icon: DrawableResource, val text: String, val onClick: () -> Unit)

@Composable
private fun NavigationGroup(vararg items: NavigationItem) {
    Column(
        modifier = Modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
    ) {
        items.forEachIndexed { index, item ->
            SegmentedListItem(
                onClick = item.onClick,
                shapes = ListItemDefaults.segmentedShapes(index, items.size),
                // The default is made for the page background, and hardly shows on the sheet.
                colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                leadingContent = {
                    Icon(painterResource(item.icon), contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                },
            ) {
                Text(item.text)
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun NavigationSheetContentPreview() = RatesTheme {
    NavigationSheetContent(appName = "Instant Currencies", version = "0.4.10", onChartSelected = {}, onAlarmsSelected = {}, onThemeSelected = {}, onAboutSelected = {})
}
