package dynoapps.exchange_rates.data

import android.content.Context
import androidx.annotation.ColorRes
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import dynoapps.exchange_rates.R
import dynoapps.exchange_rates.di.ApplicationScope
import dynoapps.exchange_rates.model.rates.IRate
import dynoapps.exchange_rates.settings.SettingsRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** [SourcesRepository] with the app's built-in sources; the selection is saved in [SettingsRepository]. */
@Singleton
class DefaultSourcesRepository @Inject constructor(
    @ApplicationContext context: Context,
    private val settings: SettingsRepository,
    @ApplicationScope scope: CoroutineScope,
) : SourcesRepository {

    private val defaults = createSources(context)

    private val _sources = MutableStateFlow(applySavedSelection(defaults, settings.sources.value))
    override val sources: StateFlow<List<CurrencySource>> = _sources.asStateFlow()

    init {
        // The saved selection may load after this repository is created.
        scope.launch {
            settings.awaitLoaded()
            _sources.value = applySavedSelection(defaults, settings.sources.value)
        }
    }

    override fun setEnabled(types: Set<Int>) {
        // Every screen needs at least one source.
        if (_sources.value.none { it.type in types }) return
        _sources.update { sources -> sources.map { it.copy(isEnabled = it.type in types) } }
        settings.setSources(_sources.value.filter { it.isEnabled }.joinToString(separator = "") { "${it.type};" })
    }

    private companion object {

        fun createSources(context: Context): List<CurrencySource> {
            fun color(@ColorRes colorRes: Int): Int = ContextCompat.getColor(context, colorRes)

            val sources = listOf(
                CurrencySource(
                    "Altın.in", CurrencyType.ALTININ, color(R.color.colorYorumlar), true,
                    listOf(IRate.USD, IRate.EUR, IRate.EUR_USD, IRate.ONS), isAverage = true,
                ),
                CurrencySource(
                    "Bigpara", CurrencyType.BIGPARA, color(R.color.colorBigPara), false,
                    listOf(IRate.USD),
                ),
                CurrencySource(
                    "Yapı Kredi", CurrencyType.YAPIKREDI, color(R.color.colorYapiKredi), false,
                    listOf(IRate.USD, IRate.EUR, IRate.ONS_TRY),
                ),
                CurrencySource(
                    "Bloomberg HT", CurrencyType.BLOOMBERGHT, color(R.color.colorBloomberg), true,
                    listOf(IRate.USD, IRate.EUR, IRate.EUR_USD, IRate.ONS), isAverage = true,
                ),
                CurrencySource(
                    "Truncgil", CurrencyType.TRUNCGIL, color(R.color.colorTruncgil), false,
                    listOf(IRate.USD, IRate.EUR, IRate.ONS_TRY),
                ),
                CurrencySource(
                    "TCMB", CurrencyType.TCMB, color(R.color.colorTcmb), false,
                    listOf(IRate.USD, IRate.EUR, IRate.EUR_USD),
                ),
            )

            // Average sources take one chart line, buy/sell sources take two.
            var index = 0
            return sources.map { source ->
                source.copy(chartIndex = index).also { index += if (source.isAverage) 1 else 2 }
            }
        }

        fun applySavedSelection(sources: List<CurrencySource>, saved: String?): List<CurrencySource> {
            if (saved.isNullOrEmpty()) return sources
            val enabledTypes = saved.split(";").mapNotNull { it.toIntOrNull() }.toSet()
            // A saved selection made only of removed sources would leave nothing enabled: keep the
            // defaults instead.
            if (sources.none { it.type in enabledTypes }) return sources
            return sources.map { it.copy(isEnabled = it.type in enabledTypes) }
        }
    }
}
