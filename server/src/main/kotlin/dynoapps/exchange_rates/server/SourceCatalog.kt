package dynoapps.exchange_rates.server

import dynoapps.exchange_rates.api.SourceColors
import dynoapps.exchange_rates.api.SourceInfo
import dynoapps.exchange_rates.data.SourceType
import dynoapps.exchange_rates.model.rates.RateType

/**
 * How clients show each source, in display order; `GET /v1/sources` sends it. The dark colours are
 * readable on the dark cards.
 */
val SOURCE_CATALOG: List<SourceInfo> = listOf(
    source(
        SourceType.ALTININ, "Altın.in", SourceColors(light = "#D4AF37", dark = "#D4AF37"),
        RateType.USD, RateType.EUR, RateType.EUR_USD, RateType.ONS,
        average = true, enabledByDefault = true,
    ),
    source(
        SourceType.BIGPARA, "Bigpara", SourceColors(light = "#F57C00", dark = "#F57C00"),
        RateType.USD,
    ),
    source(
        SourceType.YAPIKREDI, "Yapı Kredi", SourceColors(light = "#3F51B5", dark = "#A2AEF2"),
        RateType.USD, RateType.EUR, RateType.ONS_TRY,
    ),
    source(
        SourceType.BLOOMBERGHT, "Bloomberg HT", SourceColors(light = "#BD1B2D", dark = "#F19AA4"),
        RateType.USD, RateType.EUR, RateType.EUR_USD, RateType.ONS,
        average = true, enabledByDefault = true,
    ),
    source(
        SourceType.TCMB, "TCMB", SourceColors(light = "#00796B", dark = "#80CBC4"),
        RateType.USD, RateType.EUR, RateType.EUR_USD,
    ),
)

private fun source(
    type: SourceType,
    name: String,
    color: SourceColors,
    vararg rates: RateType,
    average: Boolean = false,
    enabledByDefault: Boolean = false,
) = SourceInfo(type.id, type.name, name, average, enabledByDefault, rates.map { it.name }, color)
