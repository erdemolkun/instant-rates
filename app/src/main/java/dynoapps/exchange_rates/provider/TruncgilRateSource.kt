package dynoapps.exchange_rates.provider

import dynoapps.exchange_rates.data.CurrencyType
import dynoapps.exchange_rates.model.rates.TruncgilRate
import dynoapps.exchange_rates.network.TruncgilService
import javax.inject.Inject

class TruncgilRateSource @Inject constructor(
    private val service: TruncgilService,
) : RateSource<TruncgilRate> {

    override val sourceType: Int = CurrencyType.TRUNCGIL

    override suspend fun fetch(): List<TruncgilRate> = service.rates()
}
