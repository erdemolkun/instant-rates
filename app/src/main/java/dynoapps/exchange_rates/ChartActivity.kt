package dynoapps.exchange_rates

import android.os.Bundle
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.AndroidEntryPoint
import dynoapps.exchange_rates.model.rates.IRate
import dynoapps.exchange_rates.ui.compose.PickerDialog
import dynoapps.exchange_rates.ui.compose.PickerDialogs
import dynoapps.exchange_rates.ui.compose.setRatesContent
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Live line chart of one rate type across all sources. */
@AndroidEntryPoint
class ChartActivity : BaseActivity() {


    private val viewModel: ChartViewModel by viewModels()

    private var isRefreshing by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val title = getString(
            when (viewModel.rateType) {
                IRate.EUR -> R.string.euro_tl_graph
                IRate.EUR_USD -> R.string.euro_usd_graph
                IRate.ONS -> R.string.ons_dollar_grapsh
                else -> R.string.dollar_tl_graph
            }
        )
        setRatesContent(themeMode) {
            var openDialog by rememberSaveable { mutableStateOf<PickerDialog?>(null) }
            val sources by viewModel.sources.collectAsStateWithLifecycle()
            val selectedInterval by viewModel.selectedIntervalIndex.collectAsStateWithLifecycle()
            ChartScreen(
                title = title,
                isRefreshing = isRefreshing,
                onRefresh = ::refresh,
                onBack = ::finish,
                onIntervalClick = { openDialog = PickerDialog.Interval },
                onSourcesClick = { openDialog = PickerDialog.Sources },
                chart = { modifier ->
                    RateChart(
                        modelProducer = viewModel.chartModel,
                        startMillis = viewModel.startMillis,
                        rateType = viewModel.rateType,
                        contentDescription = title,
                        modifier = modifier,
                    )
                },
            )
            PickerDialogs(
                open = openDialog,
                sources = sources,
                intervalOptions = viewModel.intervalOptions,
                selectedInterval = selectedInterval,
                onSourcesApply = viewModel::setEnabledSources,
                onIntervalApply = viewModel::selectInterval,
                onClose = { openDialog = null },
            )
        }
    }

    /** Asks every source for new rates; the indicator shows for a second. */
    private fun refresh() {
        viewModel.refresh()
        isRefreshing = true
        lifecycleScope.launch {
            delay(1_000)
            isRefreshing = false
        }
    }

    companion object {
        const val EXTRA_RATE_TYPE = "EXTRA_RATE_TYPE"
    }
}
