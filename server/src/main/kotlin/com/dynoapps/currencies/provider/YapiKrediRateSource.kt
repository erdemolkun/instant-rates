package com.dynoapps.currencies.provider

import com.dynoapps.currencies.data.SourceType
import com.dynoapps.currencies.model.rates.Rate
import com.dynoapps.currencies.network.YapiKrediService
import com.dynoapps.currencies.server.Sources

class YapiKrediRateSource(
    private val service: YapiKrediService,
) : RateSource {

    override val source: SourceType = Sources.YAPIKREDI

    override suspend fun fetch(): List<Rate> = service.rates()
}
