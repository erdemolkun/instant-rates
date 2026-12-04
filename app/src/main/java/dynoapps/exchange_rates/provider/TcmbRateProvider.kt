package dynoapps.exchange_rates.provider

import dynoapps.exchange_rates.data.CurrencyType
import dynoapps.exchange_rates.model.rates.TcmbRate
import dynoapps.exchange_rates.network.Api
import kotlinx.coroutines.CoroutineScope

/**
 * The Central Bank publishes its rates once per business day, so a downloaded bulletin is reused
 * for [MAX_AGE_MILLIS] instead of fetching the same file at the polling interval.
 */
class TcmbRateProvider(
    scope: CoroutineScope,
    pollingInterval: () -> Long,
    onResult: (List<TcmbRate>, Int) -> Unit,
) : BasePoolingProvider<TcmbRate>(scope, pollingInterval, onResult) {

    override val sourceType: Int = CurrencyType.TCMB

    private var cached: List<TcmbRate>? = null
    private var cachedAtMillis = 0L

    override suspend fun fetch(): List<TcmbRate> {
        val now = System.currentTimeMillis()
        cached?.takeIf { now - cachedAtMillis < MAX_AGE_MILLIS }?.let { return it }
        return Api.tcmbService.rates().also {
            cached = it
            cachedAtMillis = now
        }
    }

    private companion object {
        const val MAX_AGE_MILLIS = 15 * 60 * 1000L
    }
}
