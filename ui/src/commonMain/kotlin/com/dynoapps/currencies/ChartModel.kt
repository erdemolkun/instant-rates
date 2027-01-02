package com.dynoapps.currencies

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModelProducer
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * [chartState] as Vico draws it. It is a ViewModel so that it outlives a configuration change, and the
 * chart is there at once afterwards.
 */
class ChartModel(chartState: StateFlow<ChartUiState>) : ViewModel() {

    val producer = CartesianChartModelProducer()

    init {
        // One update at a time, in order; the conversion runs on Vico's background thread.
        viewModelScope.launch { chartState.collect { producer.show(it) } }
    }
}
