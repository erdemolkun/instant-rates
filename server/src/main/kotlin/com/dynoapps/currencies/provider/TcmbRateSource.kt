package com.dynoapps.currencies.provider

import com.dynoapps.currencies.data.SourceType
import com.dynoapps.currencies.model.rates.Rate
import com.dynoapps.currencies.network.TcmbService
import com.dynoapps.currencies.server.Sources

/**
 * The Central Bank publishes its rates once per business day, so a downloaded bulletin is reused
 * for [MAX_AGE_MILLIS] instead of fetching the same file at the polling interval.
 */
class TcmbRateSource(
    private val service: TcmbService,
) : RateSource {

    override val source: SourceType = Sources.TCMB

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
