package dynoapps.exchange_rates.provider

import dynoapps.exchange_rates.api.RatesServerClient
import dynoapps.exchange_rates.data.SourceType
import dynoapps.exchange_rates.model.rates.Rate

/**
 * [source]'s rates from the rates server, which fetches the sources' sites for every phone. The
 * app never calls the sites itself. [baseUrl] is the server's address.
 */
class ServerRateSource(
    override val source: SourceType,
    private val baseUrl: String,
    private val server: RatesServerClient,
) : RateSource {

    override suspend fun fetch(): List<Rate> = server.rates(baseUrl, source)
}
