package dynoapps.exchange_rates

import dynoapps.exchange_rates.alarm.Alarm
import dynoapps.exchange_rates.alarm.AlarmsRepository
import dynoapps.exchange_rates.data.CurrencySource
import dynoapps.exchange_rates.data.CurrencyType
import dynoapps.exchange_rates.data.SourcesRepository
import dynoapps.exchange_rates.event.RatesEvent
import dynoapps.exchange_rates.model.rates.IRate
import dynoapps.exchange_rates.model.rates.TruncgilRate
import dynoapps.exchange_rates.model.rates.YorumlarRate
import dynoapps.exchange_rates.settings.SettingsRepository
import dynoapps.exchange_rates.settings.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow

/** Test doubles and data shared by the JVM unit tests. */
object TestData {

    /** Altın.in: an average source for USD, EUR, EUR/USD and ounce gold. */
    val altinIn = CurrencySource(
        "Altın.in", CurrencyType.ALTININ, 0, isEnabled = true,
        supportedRates = listOf(IRate.USD, IRate.EUR, IRate.EUR_USD, IRate.ONS), isAverage = true,
    )

    /** Truncgil: a buy/sell source for USD, EUR and gram gold. */
    val truncgil = CurrencySource(
        "Truncgil", CurrencyType.TRUNCGIL, 0, isEnabled = true,
        supportedRates = listOf(IRate.USD, IRate.EUR, IRate.ONS_TRY),
    )

    /** An average USD/TRY rate, as Altın.in reports it. */
    fun avgUsd(value: Float) = YorumlarRate().apply {
        type = "dolar_guncelle"
        toRateType()
        val_real_avg = value
    }

    /** A buy/sell USD/TRY rate, as Truncgil reports it. */
    fun buySellUsd(buy: Float, sell: Float) = TruncgilRate().apply {
        type = "USD"
        toRateType()
        valueBuyReal = buy
        valueSellReal = sell
    }

    fun event(sourceType: Int, vararg rates: dynoapps.exchange_rates.model.rates.BaseRate, time: Long = 0L) =
        RatesEvent(rates.toList(), sourceType, time)

    fun alarm(id: Long, sourceType: Int, rateType: Int, value: Float, isAbove: Boolean, isEnabled: Boolean = true) =
        Alarm().apply {
            this.id = id
            this.sourceType = sourceType
            this.rateType = rateType
            this.value = value
            this.isAbove = isAbove
            this.isEnabled = isEnabled
        }

    class FakeSourcesRepository(initial: List<CurrencySource>) : SourcesRepository {
        override val sources = MutableStateFlow(initial)
        override fun setEnabled(types: Set<Int>) {
            sources.value = sources.value.map { it.copy(isEnabled = it.type in types) }
        }
    }

    /** In-memory [AlarmsRepository]: writes change [alarms] as the database would. */
    class FakeAlarmsRepository(initial: List<Alarm>) : AlarmsRepository {
        override val alarms = MutableStateFlow(initial)
        override val alarmsEnabled = MutableStateFlow(true)
        private var nextId = 100L

        override suspend fun add(alarm: Alarm): Alarm {
            alarm.id = nextId++
            alarms.value = alarms.value + alarm
            return alarm
        }

        override suspend fun delete(id: Long) {
            alarms.value = alarms.value.filterNot { it.id == id }
        }

        override suspend fun setEnabled(id: Long, enabled: Boolean) {
            alarms.value = alarms.value.map { alarm ->
                if (alarm.id == id) copyOf(alarm).also { it.isEnabled = enabled } else alarm
            }
        }

        override fun setAlarmsEnabled(enabled: Boolean) {
            alarmsEnabled.value = enabled
        }

        override fun hasAnyActive(): Boolean = alarmsEnabled.value && alarms.value.any { it.isEnabled }

        private fun copyOf(alarm: Alarm) = Alarm().apply {
            id = alarm.id
            value = alarm.value
            isAbove = alarm.isAbove
            isEnabled = alarm.isEnabled
            rateType = alarm.rateType
            sourceType = alarm.sourceType
            value_type = alarm.value_type
        }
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
