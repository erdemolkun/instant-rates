package dynoapps.exchange_rates.data

import android.content.Context
import androidx.annotation.ColorRes
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import dynoapps.exchange_rates.R
import dynoapps.exchange_rates.di.ApplicationScope
import dynoapps.exchange_rates.model.rates.RateType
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

    override fun setEnabled(types: Set<SourceType>) {
        // Every screen needs at least one source.
        if (_sources.value.none { it.type in types }) return
        _sources.update { sources -> sources.map { it.copy(isEnabled = it.type in types) } }
        settings.setSources(_sources.value.filter { it.isEnabled }.joinToString(separator = "") { "${it.type.id};" })
    }

    internal companion object {

        private fun createSources(context: Context): List<CurrencySource> {
            fun color(@ColorRes colorRes: Int): Int = ContextCompat.getColor(context, colorRes)

            val sources = listOf(
                CurrencySource(
                    "Altın.in", SourceType.ALTININ, color(R.color.colorYorumlar), true,
                    listOf(RateType.USD, RateType.EUR, RateType.EUR_USD, RateType.ONS), isAverage = true,
                ),
                CurrencySource(
                    "Bigpara", SourceType.BIGPARA, color(R.color.colorBigPara), false,
                    listOf(RateType.USD),
                ),
                CurrencySource(
                    "Yapı Kredi", SourceType.YAPIKREDI, color(R.color.colorYapiKredi), false,
                    listOf(RateType.USD, RateType.EUR, RateType.ONS_TRY),
                ),
                CurrencySource(
                    "Bloomberg HT", SourceType.BLOOMBERGHT, color(R.color.colorBloomberg), true,
                    listOf(RateType.USD, RateType.EUR, RateType.EUR_USD, RateType.ONS), isAverage = true,
                ),
                CurrencySource(
                    "Truncgil", SourceType.TRUNCGIL, color(R.color.colorTruncgil), false,
                    listOf(RateType.USD, RateType.EUR, RateType.ONS_TRY),
                ),
                CurrencySource(
                    "TCMB", SourceType.TCMB, color(R.color.colorTcmb), false,
                    listOf(RateType.USD, RateType.EUR, RateType.EUR_USD),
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
            // Ids of removed sources map to nothing.
            val enabledTypes = saved.split(";").mapNotNull { it.toIntOrNull()?.let(SourceType::fromId) }.toSet()
            // A saved selection made only of removed sources would leave nothing enabled: keep the
            // defaults instead.
            if (sources.none { it.type in enabledTypes }) return sources
            return sources.map { it.copy(isEnabled = it.type in enabledTypes) }
        }
    }
}
