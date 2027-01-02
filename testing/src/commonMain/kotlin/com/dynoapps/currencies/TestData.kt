package com.dynoapps.currencies

import com.dynoapps.currencies.alarm.Alarm
import com.dynoapps.currencies.alarm.AlarmsRepository
import com.dynoapps.currencies.data.CurrencySource
import com.dynoapps.currencies.data.RatesRepository
import com.dynoapps.currencies.data.SourceColor
import com.dynoapps.currencies.data.SourceType
import com.dynoapps.currencies.data.SourcesRepository
import com.dynoapps.currencies.event.RatesEvent
import com.dynoapps.currencies.model.rates.AvgRate
import com.dynoapps.currencies.model.rates.BuySellRate
import com.dynoapps.currencies.model.rates.Rate
import com.dynoapps.currencies.model.rates.RateType
import com.dynoapps.currencies.model.rates.ValueType
import com.dynoapps.currencies.settings.SettingsRepository
import com.dynoapps.currencies.settings.ThemeMode
import com.dynoapps.currencies.time.PollingIntervals
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow

/** Test doubles and data for the tests of the app and the shared code. */
object TestData {

    /** Altın.in: an average source for USD, EUR, EUR/USD and ounce gold. */
    val altinIn = CurrencySource(
        "Altın.in", TestSources.ALTININ, SourceColor(0, 0), isEnabled = true,
        supportedRates = listOf(RateType.USD, RateType.EUR, RateType.EUR_USD, RateType.ONS), isAverage = true,
    )

    /** Yapı Kredi: a buy/sell source for USD, EUR and gram gold. */
    val yapiKredi = CurrencySource(
        "Yapı Kredi", TestSources.YAPIKREDI, SourceColor(0, 0), isEnabled = true,
        supportedRates = listOf(RateType.USD, RateType.EUR, RateType.ONS_TRY),
    )

    /** An average USD/TRY rate, as Altın.in reports it. */
    fun avgUsd(value: Float) = AvgRate(RateType.USD, value)

    /** A buy/sell USD/TRY rate, as Yapı Kredi reports it. */
    fun buySellUsd(buy: Float, sell: Float) = BuySellRate(RateType.USD, buy = buy, sell = sell)

    fun event(source: SourceType, vararg rates: Rate, time: Long = 0L) = RatesEvent(rates.toList(), source, time)

    fun alarm(
        id: Long,
        source: SourceType,
        rateType: RateType,
        value: Float,
        isAbove: Boolean,
        isEnabled: Boolean = true,
        valueType: ValueType? = null,
    ) = Alarm(id, value, isAbove, source, rateType, valueType, isEnabled)

    class FakeSourcesRepository(initial: List<CurrencySource>) : SourcesRepository {
        override val sources = MutableStateFlow(initial)
        override val loadFailed = MutableStateFlow(false)
        val updating = mutableListOf<Boolean>()
        override fun setUpdating(updating: Boolean) {
            this.updating += updating
        }

        override fun setEnabled(types: Set<SourceType>) {
            sources.value = sources.value.map { it.copy(isEnabled = it.type in types) }
        }
    }

    /** In-memory [AlarmsRepository]: writes change [alarms] as the database would. */
    class FakeAlarmsRepository(initial: List<Alarm>) : AlarmsRepository {
        override val alarms = MutableStateFlow(initial)
        override val alarmsEnabled = MutableStateFlow(true)
        private var nextId = 100L

        override suspend fun add(alarm: Alarm): Alarm =
            alarm.copy(id = nextId++).also { alarms.value = alarms.value + it }

        override suspend fun delete(id: Long) {
            alarms.value = alarms.value.filterNot { it.id == id }
        }

        override suspend fun setEnabled(id: Long, enabled: Boolean) {
            alarms.value = alarms.value.map { if (it.id == id) it.copy(isEnabled = enabled) else it }
        }

        override fun setAlarmsEnabled(enabled: Boolean) {
            alarmsEnabled.value = enabled
        }
    }

    /** [RatesRepository] whose rates and events the test sets. */
    class FakeRatesRepository : RatesRepository {
        override val latestRates = MutableStateFlow<Map<SourceType, RatesEvent>>(emptyMap())
        override val savedRates = MutableStateFlow<Map<String, List<Rate>>>(emptyMap())
        override val rateEvents = MutableSharedFlow<RatesEvent>(extraBufferCapacity = 16)
        override val isPolling = MutableStateFlow(true)
        var refreshes = 0

        override fun setPolling(polling: Boolean) {
            isPolling.value = polling
        }

        override fun refresh() {
            refreshes++
        }
    }

    /** Two intervals, 5 and 10 seconds; 10 is selected. */
    class FakeIntervals : PollingIntervals {
        override val options = listOf("5 secs", "10 secs")
        override val selectedIndex = MutableStateFlow(1)
        override val selection = MutableStateFlow("10 secs")
        override val intervalUpdates = MutableSharedFlow<Boolean>()
        override fun select(index: Int) {
            selectedIndex.value = index
            selection.value = options[index]
        }
        override fun getPollingInterval() = listOf(5_000L, 10_000L)[selectedIndex.value]
    }

    /** Settings kept in memory. */
    class FakeSettingsRepository(
        sources: String? = null,
        pollingIntervalMillis: Long? = null,
        alarmsEnabled: Boolean = true,
        themeMode: ThemeMode = ThemeMode.SYSTEM,
        sourceList: String? = null,
        lastRates: String? = null,
    ) : SettingsRepository {
        override val isLoaded = true

        override suspend fun awaitLoaded() = Unit

        override val sources = MutableStateFlow(sources)
        override val sourceList = MutableStateFlow(sourceList)
        override val lastRates = MutableStateFlow(lastRates)
        override val pollingIntervalMillis = MutableStateFlow(pollingIntervalMillis)
        override val alarmsEnabled = MutableStateFlow(alarmsEnabled)
        override val themeMode = MutableStateFlow(themeMode)

        override fun setSources(sources: String) {
            this.sources.value = sources
        }

        override fun setSourceList(json: String) {
            sourceList.value = json
        }

        override fun setLastRates(json: String) {
            lastRates.value = json
        }

        override fun setPollingIntervalMillis(millis: Long) {
            pollingIntervalMillis.value = millis
        }

        override fun setAlarmsEnabled(enabled: Boolean) {
            alarmsEnabled.value = enabled
        }

        override fun setThemeMode(mode: ThemeMode) {
            themeMode.value = mode
        }
    }
}
