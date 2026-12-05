package dynoapps.exchange_rates.provider

import dynoapps.exchange_rates.data.SourceType
import dynoapps.exchange_rates.model.rates.Rate
import dynoapps.exchange_rates.network.BigparaService
import javax.inject.Inject

class BigparaRateSource @Inject constructor(
    private val service: BigparaService,
) : RateSource {

    override val source: SourceType = SourceType.BIGPARA

    override suspend fun fetch(): List<Rate> = service.rates(SYMBOLS)

    private companion object {
        // Only the rates Bigpara is listed for in DefaultSourcesRepository. The converter also knows EURTRY,
        // EURUSD, XAUUSD and GLDGR.
        const val SYMBOLS = "USDTRY"
    }
}
