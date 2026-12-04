package dynoapps.exchange_rates.provider

import dynoapps.exchange_rates.data.CurrencyType
import dynoapps.exchange_rates.model.rates.TruncgilRate
import dynoapps.exchange_rates.network.Api
import kotlinx.coroutines.CoroutineScope

class TruncgilRateProvider(
    scope: CoroutineScope,
    pollingInterval: () -> Long,
    onResult: (List<TruncgilRate>, Int) -> Unit,
) : BasePoolingProvider<TruncgilRate>(scope, pollingInterval, onResult) {

    override val sourceType: Int = CurrencyType.TRUNCGIL

    override suspend fun fetch(): List<TruncgilRate> = Api.truncgilService.rates()
}
