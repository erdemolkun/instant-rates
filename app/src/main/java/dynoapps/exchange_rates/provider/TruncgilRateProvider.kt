package dynoapps.exchange_rates.provider

import dynoapps.exchange_rates.data.CurrencyType
import dynoapps.exchange_rates.model.rates.TruncgilRate
import dynoapps.exchange_rates.network.Api

class TruncgilRateProvider(
    pollingInterval: () -> Long,
    onResult: (List<TruncgilRate>, Int) -> Unit,
) : BasePoolingProvider<TruncgilRate>(pollingInterval, onResult) {

    override val sourceType: Int = CurrencyType.TRUNCGIL

    override suspend fun fetch(): List<TruncgilRate> = Api.truncgilService.rates()
}
