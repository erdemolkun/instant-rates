package dynoapps.exchange_rates.provider

import dynoapps.exchange_rates.data.CurrencyType
import dynoapps.exchange_rates.model.rates.BloombergRate
import dynoapps.exchange_rates.network.BloombergService
import javax.inject.Inject

class BloombergRateSource @Inject constructor(
    private val service: BloombergService,
) : RateSource<BloombergRate> {

    override val sourceType: Int = CurrencyType.BLOOMBERGHT

    override suspend fun fetch(): List<BloombergRate> = service.rates()
}
