package dynoapps.exchange_rates

import dynoapps.exchange_rates.alarm.Alarm
import dynoapps.exchange_rates.alarm.AlarmsRepository
import dynoapps.exchange_rates.data.CurrencySource
import dynoapps.exchange_rates.data.SourceType
import dynoapps.exchange_rates.data.SourcesRepository
import dynoapps.exchange_rates.event.RatesEvent
import dynoapps.exchange_rates.model.rates.AvgRate
import dynoapps.exchange_rates.model.rates.BuySellRate
import dynoapps.exchange_rates.model.rates.Rate
import dynoapps.exchange_rates.model.rates.RateType
import dynoapps.exchange_rates.model.rates.ValueType
import dynoapps.exchange_rates.settings.SettingsRepository
import dynoapps.exchange_rates.settings.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow

/** Test doubles and data shared by the JVM unit tests. */
object TestData {

    /** Altın.in: an average source for USD, EUR, EUR/USD and ounce gold. */
    val altinIn = CurrencySource(
        "Altın.in", SourceType.ALTININ, 0, isEnabled = true,
        supportedRates = listOf(RateType.USD, RateType.EUR, RateType.EUR_USD, RateType.ONS), isAverage = true,
    )

    /** Truncgil: a buy/sell source for USD, EUR and gram gold. */
    val truncgil = CurrencySource(
        "Truncgil", SourceType.TRUNCGIL, 0, isEnabled = true,
        supportedRates = listOf(RateType.USD, RateType.EUR, RateType.ONS_TRY),
    )

    /** An average USD/TRY rate, as Altın.in reports it. */
    fun avgUsd(value: Float) = AvgRate(RateType.USD, value)

    /** A buy/sell USD/TRY rate, as Truncgil reports it. */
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

        override fun hasAnyActive(): Boolean = alarmsEnabled.value && alarms.value.any { it.isEnabled }
    }

    /** Settings kept in memory. */
    class FakeSettingsRepository(
        sources: String? = null,
        pollingIntervalMillis: Long? = null,
        alarmsEnabled: Boolean = true,
        themeMode: ThemeMode = ThemeMode.SYSTEM,
    ) : SettingsRepository {
        override val isLoaded = true

        override suspend fun awaitLoaded() = Unit

        override val sources = MutableStateFlow(sources)
        override val pollingIntervalMillis = MutableStateFlow(pollingIntervalMillis)
        override val alarmsEnabled = MutableStateFlow(alarmsEnabled)
        override val themeMode = MutableStateFlow(themeMode)

        override fun setSources(sources: String) {
            this.sources.value = sources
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
