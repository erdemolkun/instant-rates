package dynoapps.exchange_rates

import android.os.Bundle
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dynoapps.exchange_rates.model.rates.IRate
import dynoapps.exchange_rates.ui.compose.PickerDialog
import dynoapps.exchange_rates.ui.compose.PickerDialogs
import dynoapps.exchange_rates.ui.compose.setRatesContent
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Live line chart of one rate type across all sources. */
class ChartActivity : BaseActivity() {

    private val rateType: Int by lazy { intent.getIntExtra(EXTRA_RATE_TYPE, IRate.USD) }

    private val viewModel: ChartViewModel by viewModels {
        viewModelFactory {
            initializer {
                val container = App.getInstance().container
                ChartViewModel(
                    container.ratesRepository,
                    container.sourcesRepository,
                    container.pollingIntervals,
                    rateType,
                    getString(R.string.sell),
                    getString(R.string.buy),
                )
            }
        }
    }

    private var isRefreshing by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val title = getString(
            when (rateType) {
                IRate.EUR -> R.string.euro_tl_graph
                IRate.EUR_USD -> R.string.euro_usd_graph
                IRate.ONS -> R.string.ons_dollar_grapsh
                else -> R.string.dollar_tl_graph
            }
        )
        setRatesContent {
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
                chart = { modifier -> RateChart(viewModel, contentDescription = title, modifier = modifier) },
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
