package dynoapps.exchange_rates.provider

import dynoapps.exchange_rates.data.SourceType
import dynoapps.exchange_rates.model.rates.Rate
import dynoapps.exchange_rates.network.BigparaService
import dynoapps.exchange_rates.server.Sources

class BigparaRateSource(
    private val service: BigparaService,
) : RateSource {

    override val source: SourceType = Sources.BIGPARA

    override suspend fun fetch(): List<Rate> = service.rates(SYMBOLS)

    private companion object {
        // Only the rates Bigpara is listed for in SourceCatalog. The converter also knows EURTRY,
        // EURUSD, XAUUSD and GLDGR.
        const val SYMBOLS = "USDTRY"
    }
}
