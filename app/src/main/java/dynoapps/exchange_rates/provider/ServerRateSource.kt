package dynoapps.exchange_rates.provider

import dynoapps.exchange_rates.api.RatesServerClient
import dynoapps.exchange_rates.data.SourceType
import dynoapps.exchange_rates.model.rates.Rate
import dynoapps.exchange_rates.settings.SettingsRepository

/**
 * [source]'s rates from the rates server, which fetches the sources' sites for every phone. The
 * app never calls the sites itself. The server's address is read on every fetch, so changing it
 * applies from the next poll.
 */
class ServerRateSource(
    override val source: SourceType,
    private val settings: SettingsRepository,
    private val server: RatesServerClient,
) : RateSource {

    override suspend fun fetch(): List<Rate> = server.rates(settings.ratesServerUrl.value, source)
}
