package dynoapps.exchange_rates.provider

import dynoapps.exchange_rates.data.SourceType
import dynoapps.exchange_rates.model.rates.Rate
import dynoapps.exchange_rates.network.YorumlarService
import javax.inject.Inject

class YorumlarRateSource @Inject constructor(
    private val service: YorumlarService,
) : RateSource {

    override val source: SourceType = SourceType.ALTININ

    override suspend fun fetch(): List<Rate> = service.rates("ons")
}
