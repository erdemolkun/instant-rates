package dynoapps.exchange_rates.data

import dynoapps.exchange_rates.TestData
import dynoapps.exchange_rates.TestSources
import dynoapps.exchange_rates.data.DefaultSourcesRepository.Companion.applySavedSelection
import org.junit.Assert.assertEquals
import org.junit.Test

/** The source selection is saved as ids such as "1;5;". */
class SavedSourceSelectionTest {

    // Altın.in enabled by default, Yapı Kredi not.
    private val defaults = listOf(TestData.altinIn, TestData.yapiKredi.copy(isEnabled = false))

    private fun List<CurrencySource>.enabled() = filter { it.isEnabled }.map { it.type }

    @Test
    fun nothingSaved_keepsTheDefaults() {
        assertEquals(listOf(TestSources.ALTININ), applySavedSelection(defaults, null).enabled())
        assertEquals(listOf(TestSources.ALTININ), applySavedSelection(defaults, "").enabled())
    }

    @Test
    fun savedIds_enableExactlyThoseSources() {
        assertEquals(listOf(TestSources.YAPIKREDI), applySavedSelection(defaults, "5;").enabled())
        assertEquals(listOf(TestSources.ALTININ, TestSources.YAPIKREDI), applySavedSelection(defaults, "1;5;").enabled())
    }

    @Test
    fun removedSources_areIgnored() {
        // 2 was Enpara, 9 Truncgil.
        assertEquals(listOf(TestSources.YAPIKREDI), applySavedSelection(defaults, "2;5;9;").enabled())
    }

    @Test
    fun aSelectionOfOnlyRemovedSources_fallsBackToTheDefaults() {
        assertEquals(listOf(TestSources.ALTININ), applySavedSelection(defaults, "2;4;").enabled())
        assertEquals(listOf(TestSources.ALTININ), applySavedSelection(defaults, "9;").enabled())
    }

    @Test
    fun noDefaults_enableTheFirstSource() {
        val none = defaults.map { it.copy(isEnabled = false) }
        assertEquals(listOf(TestSources.ALTININ), applySavedSelection(none, null).enabled())
    }
}
