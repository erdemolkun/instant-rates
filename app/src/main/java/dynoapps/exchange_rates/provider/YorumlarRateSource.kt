package dynoapps.exchange_rates.provider

import dynoapps.exchange_rates.data.CurrencyType
import dynoapps.exchange_rates.model.rates.YorumlarRate
import dynoapps.exchange_rates.network.YorumlarService
import javax.inject.Inject

class YorumlarRateSource @Inject constructor(
    private val service: YorumlarService,
) : RateSource<YorumlarRate> {

    override val sourceType: Int = CurrencyType.ALTININ

    override suspend fun fetch(): List<YorumlarRate> = service.rates("ons")
}
