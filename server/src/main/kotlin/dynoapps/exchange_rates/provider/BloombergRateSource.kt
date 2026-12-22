package dynoapps.exchange_rates.provider

import dynoapps.exchange_rates.data.SourceType
import dynoapps.exchange_rates.model.rates.Rate
import dynoapps.exchange_rates.network.BloombergService
import dynoapps.exchange_rates.server.Sources

class BloombergRateSource(
    private val service: BloombergService,
) : RateSource {

    override val source: SourceType = Sources.BLOOMBERGHT

    override suspend fun fetch(): List<Rate> = service.rates()
}
