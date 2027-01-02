package com.dynoapps.currencies.provider

import com.dynoapps.currencies.api.RatesServerClient
import com.dynoapps.currencies.data.SourceType
import com.dynoapps.currencies.model.rates.Rate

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
