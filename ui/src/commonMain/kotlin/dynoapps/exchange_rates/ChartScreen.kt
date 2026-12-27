package dynoapps.exchange_rates

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import dynoapps.exchange_rates.ui.compose.BackButton
import dynoapps.exchange_rates.ui.compose.BarAction
import dynoapps.exchange_rates.ui.compose.RatesTheme
import dynoapps.exchange_rates.ui.resources.*
import org.jetbrains.compose.resources.stringResource

/** Test tags for [ChartScreen]. */
object ChartScreenTags {
    const val CHART = "rate_chart"
}

/**
 * The live chart of one rate type. Its [title] and the polling [interval] are in the top bar, which
 * gets smaller when the screen scrolls. Pulling down asks every source for new rates. [chart] draws
 * the chart in the given modifier's bounds.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ChartScreen(
    title: String,
    interval: String,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onBack: () -> Unit,
    onIntervalClick: () -> Unit,
    onSourcesClick: () -> Unit,
    chart: @Composable (Modifier) -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            val barColor = MaterialTheme.colorScheme.surfaceContainer
            MediumFlexibleTopAppBar(
                title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                subtitle = {
                    Text(stringResource(Res.string.interval_hint, interval), maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
                navigationIcon = { BackButton(onBack) },
                actions = {
                    BarAction(Res.drawable.ic_interval, stringResource(Res.string.time_interval), onIntervalClick)
                    BarAction(Res.drawable.ic_sources, stringResource(Res.string.sources), onSourcesClick)
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = barColor, scrolledContainerColor = barColor),
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        val layoutDirection = LocalLayoutDirection.current
        val refreshState = rememberPullToRefreshState()
        // The bottom inset goes inside the scroll, so content can scroll behind the navigation bar.
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            state = refreshState,
            indicator = {
                PullToRefreshDefaults.LoadingIndicator(
                    state = refreshState,
                    isRefreshing = isRefreshing,
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = padding.calculateStartPadding(layoutDirection),
                    top = padding.calculateTopPadding(),
                    end = padding.calculateEndPadding(layoutDirection),
                ),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = padding.calculateBottomPadding())
                    .padding(16.dp),
            ) {
                Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainer) {
                    chart(
                        Modifier
                            .fillMaxWidth()
                            .height(chartHeight(LocalWindowInfo.current.containerDpSize))
                            .padding(16.dp)
                            .testTag(ChartScreenTags.CHART),
                    )
                }
            }
        }
    }
}

/** The chart's height in a [window] this size: lower on small phones, and on them in landscape. */
internal fun chartHeight(window: DpSize): Dp {
    val shortSide = minOf(window.width, window.height)
    val isLandscape = window.width > window.height
    return when {
        shortSide >= 400.dp -> 480.dp
        shortSide >= 360.dp -> if (isLandscape) 240.dp else 420.dp
        shortSide >= 320.dp -> if (isLandscape) 216.dp else 288.dp
        else -> 288.dp
    }
}

@Preview
@Composable
private fun ChartScreenPreview() = RatesTheme {
    ChartScreen(
        title = "Dollar / TL Graph",
        interval = "10 secs",
        isRefreshing = false,
        onRefresh = {},
        onBack = {},
        onIntervalClick = {},
        onSourcesClick = {},
        chart = { modifier ->
            Box(modifier, contentAlignment = Alignment.Center) { Text("Chart") }
        },
    )
}
