package dynoapps.exchange_rates.provider

import dynoapps.exchange_rates.data.SourceType
import dynoapps.exchange_rates.model.rates.Rate
import dynoapps.exchange_rates.network.YapiKrediService
import dynoapps.exchange_rates.server.Sources

class YapiKrediRateSource(
    private val service: YapiKrediService,
) : RateSource {

    override val source: SourceType = Sources.YAPIKREDI

    override suspend fun fetch(): List<Rate> = service.rates()
}
