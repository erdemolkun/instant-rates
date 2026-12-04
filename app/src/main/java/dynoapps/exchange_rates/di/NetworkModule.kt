package dynoapps.exchange_rates.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dynoapps.exchange_rates.converters.BigparaConverter
import dynoapps.exchange_rates.converters.BloombergConverter
import dynoapps.exchange_rates.converters.SingleConverterFactory
import dynoapps.exchange_rates.converters.TcmbConverter
import dynoapps.exchange_rates.converters.TruncgilConverter
import dynoapps.exchange_rates.converters.YapiKrediConverter
import dynoapps.exchange_rates.converters.YorumlarConverter
import dynoapps.exchange_rates.network.BigparaService
import dynoapps.exchange_rates.network.BloombergService
import dynoapps.exchange_rates.network.TcmbService
import dynoapps.exchange_rates.network.TruncgilService
import dynoapps.exchange_rates.network.YapiKrediService
import dynoapps.exchange_rates.network.YorumlarService
import java.util.concurrent.TimeUnit
import javax.inject.Singleton
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import retrofit2.Converter
import retrofit2.Retrofit

/** The HTTP client and one Retrofit service per rate source, each with its own converter. */
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun okHttpClient(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    @Provides
    @Singleton
    fun yorumlarService(client: OkHttpClient): YorumlarService =
        client.create("https://yorum.altin.in/", YorumlarConverter)

    @Provides
    @Singleton
    fun bigparaService(client: OkHttpClient): BigparaService =
        client.create("https://api-bigpara.hurriyet.com.tr/", BigparaConverter)

    @Provides
    @Singleton
    fun bloombergService(client: OkHttpClient): BloombergService =
        client.create("https://www.bloomberght.com/", BloombergConverter)

    @Provides
    @Singleton
    fun yapiKrediService(client: OkHttpClient): YapiKrediService =
        client.create("https://www.yapikredi.com.tr/", YapiKrediConverter)

    @Provides
    @Singleton
    fun truncgilService(client: OkHttpClient): TruncgilService =
        client.create("https://finans.truncgil.com/", TruncgilConverter)

    @Provides
    @Singleton
    fun tcmbService(client: OkHttpClient): TcmbService =
        client.create("https://www.tcmb.gov.tr/", TcmbConverter)

    private inline fun <reified S> OkHttpClient.create(baseUrl: String, converter: Converter<ResponseBody, *>): S =
        Retrofit.Builder()
            .client(this)
            .baseUrl(baseUrl)
            // The services are suspend functions: Retrofit runs each call, including the
            // conversion, on OkHttp's threads, so they are safe to call from the main thread.
            .addConverterFactory(SingleConverterFactory(converter))
            .build()
            .create(S::class.java)
}
