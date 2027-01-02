package com.dynoapps.currencies.api

import com.dynoapps.currencies.event.RatesEvent
import com.dynoapps.currencies.model.rates.AvgRate
import com.dynoapps.currencies.model.rates.BuySellRate
import com.dynoapps.currencies.model.rates.Rate
import com.dynoapps.currencies.model.rates.RateType
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

// The JSON the server sends from `GET /v1/rates`, shared so the app can read it.
// Sources and rate types are sent by name. Unknown rate types are skipped when reading, so an older
// app keeps working when the server adds one.

/** The latest rates of every source the server polls, with when each was fetched. */
@Serializable
data class RatesResponse(val sources: List<SourceRates>) {

    /** The rates as text, for the app to keep between runs. */
    fun toJson(): String = RatesJson.encodeToString(serializer(), this)

    companion object {
        /** Reads what [toJson] or the server wrote. Throws [IllegalArgumentException] if it can't. */
        fun fromJson(json: String): RatesResponse = RatesJson.decodeFromString(serializer(), json)
    }
}

@Serializable
data class SourceRates(
    val source: String,
    /** Epoch milliseconds. */
    val fetchedAt: Long,
    val rates: List<RateDto>,
)

/** An average rate has [value]; a buy/sell rate has [buy] and [sell]. */
@Serializable
data class RateDto(
    val type: String,
    val value: Float? = null,
    val buy: Float? = null,
    val sell: Float? = null,
)

/** How the API reads and writes JSON: fields it doesn't know are skipped, nulls are left out. */
/** The header carrying the app's Firebase App Check token on rates server requests. */
const val APP_CHECK_HEADER = "X-Firebase-AppCheck"

val RatesJson = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
}

fun RatesEvent.toDto() = SourceRates(source.name, fetchTime, rates.map { it.toDto() })

fun Rate.toDto() = when (this) {
    is AvgRate -> RateDto(type.name, value = value)
    is BuySellRate -> RateDto(type.name, buy = buy, sell = sell)
}

/** The rates this version knows; unknown rate types are skipped. */
fun SourceRates.toRates(): List<Rate> = rates.mapNotNull { it.toRate() }

/** The rate, or null for an unknown rate type or a malformed entry. */
fun RateDto.toRate(): Rate? {
    val type = RateType.entries.firstOrNull { it.name == type } ?: return null
    return when {
        value != null -> AvgRate(type, value)
        buy != null && sell != null -> BuySellRate(type, buy = buy, sell = sell)
        else -> null
    }
}
