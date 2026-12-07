package dynoapps.exchange_rates.provider

import dynoapps.exchange_rates.data.SourceType
import dynoapps.exchange_rates.model.rates.Rate
import dynoapps.exchange_rates.network.TcmbService
import javax.inject.Inject

/**
 * The Central Bank publishes its rates once per business day, so a downloaded bulletin is reused
 * for [MAX_AGE_MILLIS] instead of fetching the same file at the polling interval.
 */
class TcmbRateSource @Inject constructor(
    private val service: TcmbService,
) : RateSource {

    override val source: SourceType = SourceType.TCMB

    private var cached: List<Rate>? = null
    private var cachedAtMillis = 0L

    override suspend fun fetch(): List<Rate> {
        val now = System.currentTimeMillis()
        cached?.takeIf { now - cachedAtMillis < MAX_AGE_MILLIS }?.let { return it }
        return service.rates().also {
            cached = it
            cachedAtMillis = now
        }
    }

    private companion object {
        const val MAX_AGE_MILLIS = 15 * 60 * 1000L
    }
}
