package dynoapps.exchange_rates.provider

import dynoapps.exchange_rates.api.RatesServerClient
import dynoapps.exchange_rates.data.SourceType
import dynoapps.exchange_rates.model.rates.Rate
import dynoapps.exchange_rates.settings.SettingsRepository

/**
 * [site]'s rates, from the rates server while the setting is on and from [site] itself otherwise.
 * The setting is read on every fetch, so switching it applies from the next poll.
 */
class ServerOrSiteRateSource(
    private val site: RateSource,
    private val settings: SettingsRepository,
    private val server: RatesServerClient,
) : RateSource {

    override val source: SourceType
        get() = site.source

    override suspend fun fetch(): List<Rate> {
        val setting = settings.ratesServer.value
        return if (setting.enabled) server.rates(setting.url, source) else site.fetch()
    }
}
