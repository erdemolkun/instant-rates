package dynoapps.exchange_rates.api

import kotlinx.serialization.Serializable

// The JSON the server sends from `GET /v1/sources`: everything a client needs to list the sources
// and show their rates, so clients have no list of their own.

/** The sources the server has rates for, in display order. */
@Serializable
data class SourcesResponse(val sources: List<SourceInfo>) {

    /** The list as text, for the app to keep between runs. */
    fun toJson(): String = RatesJson.encodeToString(serializer(), this)

    companion object {
        /** Reads what [toJson] or the server wrote. Throws [IllegalArgumentException] if it can't. */
        fun fromJson(json: String): SourcesResponse = RatesJson.decodeFromString(serializer(), json)
    }
}

@Serializable
data class SourceInfo(
    /** Never changes and is never reused: the app stores it in alarms and settings. */
    val id: Int,
    /** The name `GET /v1/rates` uses for this source, such as "BANK". */
    val source: String,
    /** The name to show. */
    val name: String,
    /** Whether its rates have one average value; otherwise they have a buying and a selling price. */
    val average: Boolean,
    /** Whether it is shown until the user chooses their sources. */
    val enabledByDefault: Boolean,
    /** The rate types it provides, by name, such as "USD". */
    val rates: List<String>,
    val color: SourceColors,
    /** The source's own site, for people to visit. Missing from older servers and saved lists. */
    val website: String? = null,
)

/** The source's colour in the light and dark themes, as "#RRGGBB". */
@Serializable
data class SourceColors(val light: String, val dark: String)
