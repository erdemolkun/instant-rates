package dynoapps.exchange_rates

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dynoapps.exchange_rates.data.CurrencySource
import dynoapps.exchange_rates.data.SourceColor
import dynoapps.exchange_rates.data.SourceType
import dynoapps.exchange_rates.model.rates.RateType
import dynoapps.exchange_rates.ui.compose.MaxContentWidth
import dynoapps.exchange_rates.ui.compose.RatesTheme
import dynoapps.exchange_rates.ui.compose.RatesTopAppBar
import dynoapps.exchange_rates.ui.compose.SourceDot
import dynoapps.exchange_rates.ui.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * The app's name and [version], and every source in its colour with its web site. Tapping a source calls
 * [onOpenWebsite] with it.
 */
@Composable
fun AboutScreen(
    sources: List<CurrencySource>,
    onOpenWebsite: (website: String) -> Unit,
    onBack: () -> Unit,
    // From the app: a debug build has a name of its own.
    appName: String,
    version: String,
) {
    Scaffold(
        topBar = { RatesTopAppBar(title = stringResource(Res.string.about), onBack = onBack) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(padding)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = MaxContentWidth).fillMaxWidth()) {
                AppHeader(appName, version)
                Text(
                    text = stringResource(Res.string.rate_sources),
                    style = MaterialTheme.typography.titleSmallEmphasized,
                    modifier = Modifier.padding(start = 8.dp, top = 24.dp),
                )
                Text(
                    text = stringResource(if (sources.isEmpty()) Res.string.sources_loading else Res.string.rate_sources_hint),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(start = 8.dp, top = 4.dp, end = 8.dp, bottom = 12.dp),
                )
                Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                    sources.forEachIndexed { index, source -> SourceItem(source, index, sources.size, onOpenWebsite) }
                }
            }
        }
    }
}

@Composable
private fun AppHeader(appName: String, version: String) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            painterResource(Res.drawable.ic_logo),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(72.dp),
        )
        Text(appName, style = MaterialTheme.typography.titleLargeEmphasized)
        Text(
            text = stringResource(Res.string.version_placeholder, version),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

/** A source with its site, or only its name when the server didn't send one. */
@Composable
private fun SourceItem(source: CurrencySource, index: Int, count: Int, onOpenWebsite: (website: String) -> Unit) {
    val shapes = ListItemDefaults.segmentedShapes(index, count)
    val colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    val website = source.website
    if (website == null) {
        SegmentedListItem(shapes = shapes, colors = colors, leadingContent = { SourceDot(source.color) }) { Text(source.name) }
    } else {
        SegmentedListItem(
            onClick = { onOpenWebsite(website) },
            shapes = shapes,
            colors = colors,
            verticalAlignment = Alignment.CenterVertically,
            leadingContent = { SourceDot(source.color) },
            supportingContent = { Text(website.removePrefix("https://").removePrefix("www.").removeSuffix("/")) },
            trailingContent = {
                Icon(painterResource(Res.drawable.ic_open), contentDescription = null, modifier = Modifier.size(20.dp))
            },
        ) {
            Text(source.name)
        }
    }
}

@Preview
@Composable
private fun AboutScreenPreview() = RatesTheme {
    AboutScreen(
        sources = listOf(
            CurrencySource("Source A", SourceType(1), SourceColor(0xFFD4AF37.toInt(), 0xFFD4AF37.toInt()), true, listOf(RateType.USD), website = "https://a.example/"),
            CurrencySource("Source B", SourceType(2), SourceColor(0xFFBD1B2D.toInt(), 0xFFF19AA4.toInt()), true, listOf(RateType.USD)),
        ),
        onOpenWebsite = {},
        onBack = {},
        appName = "Instant Currencies",
        version = "0.7",
    )
}
