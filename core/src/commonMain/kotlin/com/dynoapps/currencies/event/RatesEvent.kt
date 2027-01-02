package com.dynoapps.currencies.event

import com.dynoapps.currencies.data.SourceType
import com.dynoapps.currencies.model.rates.Rate

/** The [rates] one fetch from [source] returned, at [fetchTime] (epoch milliseconds). */
data class RatesEvent(
    val rates: List<Rate>,
    val source: SourceType,
    val fetchTime: Long,
)
