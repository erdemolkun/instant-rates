package dynoapps.exchange_rates.provider

import dynoapps.exchange_rates.data.SourceType
import dynoapps.exchange_rates.model.rates.Rate
import dynoapps.exchange_rates.network.YapiKrediService
import javax.inject.Inject

class YapiKrediRateSource @Inject constructor(
    private val service: YapiKrediService,
) : RateSource {

    override val source: SourceType = SourceType.YAPIKREDI

    override suspend fun fetch(): List<Rate> = service.rates()
}
