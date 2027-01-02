package com.dynoapps.currencies.provider

import com.dynoapps.currencies.data.SourceType
import com.dynoapps.currencies.model.rates.Rate
import com.dynoapps.currencies.network.BigparaService
import com.dynoapps.currencies.server.Sources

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
