package dynoapps.exchange_rates.provider

import dynoapps.exchange_rates.data.CurrencyType
import dynoapps.exchange_rates.model.rates.YapıKrediRate
import dynoapps.exchange_rates.network.Api
import kotlinx.coroutines.CoroutineScope

class YapıKrediRateProvider(
    scope: CoroutineScope,
    pollingInterval: () -> Long,
    onResult: (List<YapıKrediRate>, Int) -> Unit,
) : BasePoolingProvider<YapıKrediRate>(scope, pollingInterval, onResult) {

    override val sourceType: Int = CurrencyType.YAPIKREDI

    override suspend fun fetch(): List<YapıKrediRate> = Api.yapiKrediService.rates()
}
