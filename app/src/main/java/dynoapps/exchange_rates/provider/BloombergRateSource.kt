package dynoapps.exchange_rates.provider

import dynoapps.exchange_rates.data.SourceType
import dynoapps.exchange_rates.model.rates.Rate
import dynoapps.exchange_rates.network.BloombergService
import javax.inject.Inject

class BloombergRateSource @Inject constructor(
    private val service: BloombergService,
) : RateSource {

    override val source: SourceType = SourceType.BLOOMBERGHT

    override suspend fun fetch(): List<Rate> = service.rates()
}
