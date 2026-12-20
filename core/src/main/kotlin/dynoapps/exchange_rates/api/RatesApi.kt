package dynoapps.exchange_rates.api

import dynoapps.exchange_rates.data.SourceType
import dynoapps.exchange_rates.event.RatesEvent
import dynoapps.exchange_rates.model.rates.AvgRate
import dynoapps.exchange_rates.model.rates.BuySellRate
import dynoapps.exchange_rates.model.rates.Rate
import dynoapps.exchange_rates.model.rates.RateType
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

// The JSON the server sends from `GET /v1/rates`, shared so the app can read it.
// Enums are sent by name, such as "USD" or "ALTININ"; unknown names are skipped when reading, so an
// older app keeps working when the server adds a source or rate type.

/** The latest rates of every source the server polls, with when each was fetched. */
@Serializable
data class RatesResponse(val sources: List<SourceRates>)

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

/** The event, or null for a source this version doesn't know. Unknown rate types are skipped. */
fun SourceRates.toEvent(): RatesEvent? {
    val source = SourceType.entries.firstOrNull { it.name == source } ?: return null
    return RatesEvent(rates.mapNotNull { it.toRate() }, source, fetchedAt)
}

/** The rate, or null for an unknown rate type or a malformed entry. */
fun RateDto.toRate(): Rate? {
    val type = RateType.entries.firstOrNull { it.name == type } ?: return null
    return when {
        value != null -> AvgRate(type, value)
        buy != null && sell != null -> BuySellRate(type, buy = buy, sell = sell)
        else -> null
    }
}
