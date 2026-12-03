package dynoapps.exchange_rates

import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.annotation.ColorRes
import androidx.core.content.ContextCompat
import dynoapps.exchange_rates.data.CurrencySource
import dynoapps.exchange_rates.data.CurrencyType
import dynoapps.exchange_rates.interfaces.ValueType
import dynoapps.exchange_rates.model.rates.IRate
import dynoapps.exchange_rates.ui.compose.MultiChoiceDialog
import dynoapps.exchange_rates.ui.compose.showComposeDialog
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/** The rate sources the app knows about and which of them the user enabled. */
object SourcesManager {

    private val _sourceUpdates = MutableSharedFlow<Unit>(extraBufferCapacity = 8)

    /** Emits whenever the user changes the enabled sources. */
    val sourceUpdates: SharedFlow<Unit> = _sourceUpdates.asSharedFlow()

    private val sources: List<CurrencySource> by lazy { createSources() }

    fun getCurrencySources(): List<CurrencySource> = sources

    fun getSource(sourceType: Int): CurrencySource? = sources.firstOrNull { it.type == sourceType }

    fun getSourceName(type: Int): String = getSource(type)?.name.orEmpty()

    fun getSourceName(type: Int, valueType: Int): String {
        val postFix = when (valueType) {
            ValueType.SELL -> " " + App.context().getString(R.string.sell)
            ValueType.BUY -> " " + App.context().getString(R.string.buy)
            else -> ""
        }
        return getSourceName(type) + postFix
    }

    fun isAvgType(type: Int): Boolean = type == CurrencyType.ALTININ || type == CurrencyType.BLOOMBERGHT

    fun selectSources(activity: ComponentActivity) {
        activity.showComposeDialog { dismiss ->
            MultiChoiceDialog(
                title = activity.getString(R.string.select_sources),
                items = sources.map { it.name },
                initialChecked = sources.map { it.isEnabled },
                confirmText = activity.getString(R.string.apply),
                dismissText = activity.getString(R.string.dismiss),
                onConfirm = { checked ->
                    // Keep the dialog open when nothing is selected.
                    if (checked.none { it }) {
                        Toast.makeText(activity, R.string.select_at_least_one_source, Toast.LENGTH_SHORT).show()
                    } else {
                        sources.forEachIndexed { index, source -> source.isEnabled = checked[index] }
                        _sourceUpdates.tryEmit(Unit)
                        saveSources()
                        dismiss()
                    }
                },
                onDismiss = dismiss,
            )
        }
    }

    private fun saveSources() {
        Prefs.saveSources(sources.filter { it.isEnabled }.joinToString(separator = "") { "${it.type};" })
    }

    private fun color(@ColorRes colorRes: Int): Int = ContextCompat.getColor(App.context(), colorRes)

    private fun createSources(): List<CurrencySource> {
        val onlyUsdTry = intArrayOf(IRate.USD)
        val altinInSupported = intArrayOf(IRate.USD, IRate.EUR, IRate.EUR_USD, IRate.ONS)
        val yapikrediSupported = intArrayOf(IRate.USD, IRate.EUR, IRate.ONS_TRY)
        val bloombergSupported = intArrayOf(IRate.USD, IRate.EUR, IRate.EUR_USD, IRate.ONS)
        val truncgilSupported = intArrayOf(IRate.USD, IRate.EUR, IRate.ONS_TRY)
        val tcmbSupported = intArrayOf(IRate.USD, IRate.EUR, IRate.EUR_USD)

        val sources = listOf(
            CurrencySource("Altın.in", CurrencyType.ALTININ, color(R.color.colorYorumlar), true, altinInSupported),
            CurrencySource("Bigpara", CurrencyType.BIGPARA, color(R.color.colorBigPara), false, onlyUsdTry),
            CurrencySource("Yapı Kredi", CurrencyType.YAPIKREDI, color(R.color.colorYapiKredi), false, yapikrediSupported),
            CurrencySource("Bloomberg HT", CurrencyType.BLOOMBERGHT, color(R.color.colorBloomberg), true, bloombergSupported),
            CurrencySource("Truncgil", CurrencyType.TRUNCGIL, color(R.color.colorTruncgil), false, truncgilSupported),
            CurrencySource("TCMB", CurrencyType.TCMB, color(R.color.colorTcmb), false, tcmbSupported),
        )

        // Average sources take one chart line, buy/sell sources take two.
        var index = 0
        for (source in sources) {
            source.chartIndex = index
            index += if (isAvgType(source.type)) 1 else 2
        }

        applySavedSelection(sources)
        return sources
    }

    private fun applySavedSelection(sources: List<CurrencySource>) {
        val saved = Prefs.getSources()
        if (saved.isNullOrEmpty()) return
        val enabledTypes = saved.split(";").mapNotNull { it.toIntOrNull() }.toSet()
        // A saved selection made only of removed sources would leave nothing enabled: keep the
        // defaults instead.
        if (sources.none { it.type in enabledTypes }) return
        sources.forEach { it.isEnabled = it.type in enabledTypes }
    }
}
