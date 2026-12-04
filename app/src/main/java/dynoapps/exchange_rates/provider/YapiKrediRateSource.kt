package dynoapps.exchange_rates.provider

import dynoapps.exchange_rates.data.CurrencyType
import dynoapps.exchange_rates.model.rates.YapiKrediRate
import dynoapps.exchange_rates.network.YapiKrediService
import javax.inject.Inject

class YapiKrediRateSource @Inject constructor(
    private val service: YapiKrediService,
) : RateSource<YapiKrediRate> {

    override val sourceType: Int = CurrencyType.YAPIKREDI

    override suspend fun fetch(): List<YapiKrediRate> = service.rates()
}
