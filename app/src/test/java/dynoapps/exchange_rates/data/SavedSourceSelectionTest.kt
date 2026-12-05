package dynoapps.exchange_rates.data

import dynoapps.exchange_rates.TestData
import dynoapps.exchange_rates.data.DefaultSourcesRepository.Companion.applySavedSelection
import org.junit.Assert.assertEquals
import org.junit.Test

/** The source selection is saved as ids such as "1;9;". */
class SavedSourceSelectionTest {

    // Altın.in enabled by default, Truncgil not.
    private val defaults = listOf(TestData.altinIn, TestData.truncgil.copy(isEnabled = false))

    private fun List<CurrencySource>.enabled() = filter { it.isEnabled }.map { it.type }

    @Test
    fun nothingSaved_keepsTheDefaults() {
        assertEquals(listOf(SourceType.ALTININ), applySavedSelection(defaults, null).enabled())
        assertEquals(listOf(SourceType.ALTININ), applySavedSelection(defaults, "").enabled())
    }

    @Test
    fun savedIds_enableExactlyThoseSources() {
        assertEquals(listOf(SourceType.TRUNCGIL), applySavedSelection(defaults, "9;").enabled())
        assertEquals(listOf(SourceType.ALTININ, SourceType.TRUNCGIL), applySavedSelection(defaults, "1;9;").enabled())
    }

    @Test
    fun removedSources_areIgnored() {
        // 2 was Enpara.
        assertEquals(listOf(SourceType.TRUNCGIL), applySavedSelection(defaults, "2;9;").enabled())
    }

    @Test
    fun aSelectionOfOnlyRemovedSources_fallsBackToTheDefaults() {
        assertEquals(listOf(SourceType.ALTININ), applySavedSelection(defaults, "2;4;").enabled())
    }
}
