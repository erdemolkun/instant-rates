package dynoapps.exchange_rates.event

import dynoapps.exchange_rates.data.SourceType
import dynoapps.exchange_rates.model.rates.Rate

/** The [rates] one fetch from [source] returned, at [fetchTime] (epoch milliseconds). */
data class RatesEvent(
    val rates: List<Rate>,
    val source: SourceType,
    val fetchTime: Long,
)
