package com.dynoapps.currencies.provider

import com.dynoapps.currencies.data.SourceType
import com.dynoapps.currencies.model.rates.Rate
import com.dynoapps.currencies.network.BloombergService
import com.dynoapps.currencies.server.Sources

class BloombergRateSource(
    private val service: BloombergService,
) : RateSource {

    override val source: SourceType = Sources.BLOOMBERGHT

    override suspend fun fetch(): List<Rate> = service.rates()
}
