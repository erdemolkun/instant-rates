package dynoapps.exchange_rates.network

import dynoapps.exchange_rates.converters.BigparaConverter
import dynoapps.exchange_rates.converters.BloombergConverter
import dynoapps.exchange_rates.converters.SingleConverterFactory
import dynoapps.exchange_rates.converters.TcmbConverter
import dynoapps.exchange_rates.converters.TruncgilConverter
import dynoapps.exchange_rates.converters.YapiKrediConverter
import dynoapps.exchange_rates.converters.YorumlarConverter
import java.util.concurrent.TimeUnit
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import retrofit2.Converter
import retrofit2.Retrofit

/**
 * Creates the Retrofit service of each rate source, with its base URL and converter. The app and
 * the server share it. Calls go through [callFactory], usually an [OkHttpClient]; the app passes
 * one that builds its client on the first call.
 */
class RateServiceFactory(private val callFactory: Call.Factory) {

    fun yorumlar(): YorumlarService = create(YORUMLAR_URL, YorumlarConverter)

    fun bigpara(): BigparaService = create(BIGPARA_URL, BigparaConverter)

    fun bloomberg(): BloombergService = create(BLOOMBERG_URL, BloombergConverter)

    fun yapiKredi(): YapiKrediService = create(YAPIKREDI_URL, YapiKrediConverter)

    fun truncgil(): TruncgilService = create(TRUNCGIL_URL, TruncgilConverter)

    fun tcmb(): TcmbService = create(TCMB_URL, TcmbConverter)

    private inline fun <reified S> create(baseUrl: String, converter: Converter<ResponseBody, *>): S =
        Retrofit.Builder()
            .callFactory(callFactory)
            .baseUrl(baseUrl)
            // The services are suspend functions: Retrofit runs each call, including the
            // conversion, on OkHttp's threads, so they are safe to call from any thread.
            .addConverterFactory(SingleConverterFactory(converter))
            .build()
            .create(S::class.java)

    companion object {
        const val YORUMLAR_URL = "https://yorum.altin.in/"
        const val BIGPARA_URL = "https://api-bigpara.hurriyet.com.tr/"
        const val BLOOMBERG_URL = "https://www.bloomberght.com/"
        const val YAPIKREDI_URL = "https://www.yapikredi.com.tr/"
        const val TRUNCGIL_URL = "https://finans.truncgil.com/"
        const val TCMB_URL = "https://www.tcmb.gov.tr/"

        /** The HTTP client the rate sources need: short timeouts, since they're polled again soon. */
        fun httpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .build()
    }
}
