package dynoapps.exchange_rates.provider

import dynoapps.exchange_rates.data.CurrencyType
import dynoapps.exchange_rates.model.rates.BigparaRate
import dynoapps.exchange_rates.network.Api

class BigparaRateProvider(
    pollingInterval: () -> Long,
    onResult: (List<BigparaRate>, Int) -> Unit,
) : BasePoolingProvider<BigparaRate>(pollingInterval, onResult) {

    override val sourceType: Int = CurrencyType.BIGPARA

    override suspend fun fetch(): List<BigparaRate> = Api.bigparaService.rates(SYMBOLS)

    private companion object {
        // Only the rates Bigpara is listed for in DefaultSourcesRepository. The converter also knows EURTRY,
        // EURUSD, XAUUSD and GLDGR.
        const val SYMBOLS = "USDTRY"
    }
}
