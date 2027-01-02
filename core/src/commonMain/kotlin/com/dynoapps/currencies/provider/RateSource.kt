package com.dynoapps.currencies.provider

import com.dynoapps.currencies.data.SourceType
import com.dynoapps.currencies.model.rates.Rate

/** Fetches the rates of one source. [PollingProvider] decides when. */
interface RateSource {

    val source: SourceType

    /** Fetches the rates once. Main-safe. */
    suspend fun fetch(): List<Rate>
}
