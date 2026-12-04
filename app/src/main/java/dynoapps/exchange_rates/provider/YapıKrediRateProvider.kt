package dynoapps.exchange_rates.provider

import dynoapps.exchange_rates.data.CurrencyType
import dynoapps.exchange_rates.model.rates.YapıKrediRate
import dynoapps.exchange_rates.network.Api

class YapıKrediRateProvider(
    pollingInterval: () -> Long,
    onResult: (List<YapıKrediRate>, Int) -> Unit,
) : BasePoolingProvider<YapıKrediRate>(pollingInterval, onResult) {

    override val sourceType: Int = CurrencyType.YAPIKREDI

    override suspend fun fetch(): List<YapıKrediRate> = Api.yapiKrediService.rates()
}
