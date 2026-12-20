package dynoapps.exchange_rates.network

import dynoapps.exchange_rates.model.rates.Rate
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.Query

interface BigparaService {
    /** [symbols] is a comma-separated list of Bigpara symbol codes, such as "USDTRY,EURTRY". */
    @GET("api/trade/current")
    suspend fun rates(@Query("Symbols") symbols: String): List<Rate>
}

interface BloombergService {
    /** The JSON behind the site's market slider: USD, EUR, EUR/USD and gold, among others. */
    @GET("finance-slider-data")
    suspend fun rates(): List<Rate>
}

interface YapiKrediService {
    /** The rates the bank's exchange rates page loads; see [dynoapps.exchange_rates.converters.YapiKrediConverter]. */
    @GET("api/exchange-rates/all")
    suspend fun rates(): List<Rate>
}

interface TruncgilService {
    /** Currencies and gold prices, refreshed every few minutes. */
    @GET("v4/today.json")
    suspend fun rates(): List<Rate>
}

interface TcmbService {
    /** The Central Bank's indicative rates, published once each business day. */
    @GET("kurlar/today.xml")
    suspend fun rates(): List<Rate>
}

interface YorumlarService {
    @Headers("Content-Type:text/html; Charset=iso-8859-9")
    @GET("guncel.asp")
    suspend fun rates(@Query("ajax") type: String): List<Rate>
}
