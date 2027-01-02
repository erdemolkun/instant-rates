package com.dynoapps.currencies.provider

import com.dynoapps.currencies.data.SourceType
import com.dynoapps.currencies.model.rates.Rate
import com.dynoapps.currencies.network.YorumlarService
import com.dynoapps.currencies.server.Sources

class YorumlarRateSource(
    private val service: YorumlarService,
) : RateSource {

    override val source: SourceType = Sources.ALTININ

    override suspend fun fetch(): List<Rate> = service.rates("ons")
}
