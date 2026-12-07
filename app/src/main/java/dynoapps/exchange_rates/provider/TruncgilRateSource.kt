package dynoapps.exchange_rates.provider

import dynoapps.exchange_rates.data.SourceType
import dynoapps.exchange_rates.model.rates.Rate
import dynoapps.exchange_rates.network.TruncgilService
import javax.inject.Inject

class TruncgilRateSource @Inject constructor(
    private val service: TruncgilService,
) : RateSource {

    override val source: SourceType = SourceType.TRUNCGIL

    override suspend fun fetch(): List<Rate> = service.rates()
}
