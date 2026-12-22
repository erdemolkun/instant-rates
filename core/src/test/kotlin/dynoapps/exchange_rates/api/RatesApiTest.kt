package dynoapps.exchange_rates.api

import dynoapps.exchange_rates.data.SourceType
import dynoapps.exchange_rates.event.RatesEvent
import dynoapps.exchange_rates.model.rates.AvgRate
import dynoapps.exchange_rates.model.rates.BuySellRate
import dynoapps.exchange_rates.model.rates.RateType
import org.junit.Assert.assertEquals
import org.junit.Test

class RatesApiTest {

    private val events = listOf(
        RatesEvent(listOf(AvgRate(RateType.USD, 41.5f)), SourceType(1, "ALTININ"), 1_000L),
        RatesEvent(listOf(BuySellRate(RateType.EUR, buy = 48.1f, sell = 48.3f)), SourceType(5, "YAPIKREDI"), 2_000L),
    )

    @Test
    fun json_roundTrip() {
        val json = RatesJson.encodeToString(RatesResponse.serializer(), RatesResponse(events.map { it.toDto() }))
        val read = RatesJson.decodeFromString(RatesResponse.serializer(), json)
        assertEquals(events.map { it.rates }, read.sources.map { it.toRates() })
        assertEquals(listOf("ALTININ" to 1_000L, "YAPIKREDI" to 2_000L), read.sources.map { it.source to it.fetchedAt })
    }

    @Test
    fun json_isCompact_andUsesNames() {
        val json = RatesJson.encodeToString(RatesResponse.serializer(), RatesResponse(events.take(1).map { it.toDto() }))
        assertEquals("""{"sources":[{"source":"ALTININ","fetchedAt":1000,"rates":[{"type":"USD","value":41.5}]}]}""", json)
    }

    @Test
    fun unknownRateTypesAndFields_areSkipped() {
        val json = """{"sources":[
            {"source":"ALTININ","fetchedAt":1,"rates":[{"type":"USD","value":41.0,"trend":"up"},{"type":"GBP","value":55.0}]}
        ],"serverVersion":2}"""
        val sources = RatesJson.decodeFromString(RatesResponse.serializer(), json).sources

        assertEquals(listOf(AvgRate(RateType.USD, 41f)), sources.single().toRates())
    }

    @Test
    fun theSourceList_survivesBeingSaved() {
        val list = SourcesResponse(
            listOf(SourceInfo(5, "BANK", "Bank", average = false, enabledByDefault = true, listOf("USD"), SourceColors("#112233", "#AABBCC"))),
        )
        assertEquals(list, SourcesResponse.fromJson(list.toJson()))
    }
}
