package dynoapps.exchange_rates.data

import android.app.Application
import dynoapps.exchange_rates.TestData.FakeSettingsRepository
import dynoapps.exchange_rates.TestSources
import dynoapps.exchange_rates.api.SourceColors
import dynoapps.exchange_rates.api.SourceInfo
import dynoapps.exchange_rates.api.SourcesResponse
import dynoapps.exchange_rates.data.DefaultSourcesRepository.Companion.UPDATE_EVERY
import dynoapps.exchange_rates.model.rates.RateType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The app has no sources of its own: it lists what the server does, and remembers the last list. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36])
class DefaultSourcesRepositoryTest {

    private val altinIn = SourceInfo(
        1, "ALTININ", "Altın.in", average = true, enabledByDefault = true, listOf("USD", "GBP"), SourceColors("#D4AF37", "#D4AF38"),
        website = "https://altin.example/",
    )
    private val yapiKredi = SourceInfo(
        5, "YAPIKREDI", "Yapı Kredi", average = false, enabledByDefault = false, listOf("USD", "ONS_TRY"), SourceColors("#3F51B5", "nonsense"),
        website = "intent://not-a-web-site",
    )

    private var answer: () -> SourcesResponse = { SourcesResponse(listOf(altinIn, yapiKredi)) }
    private var requests = 0
    private val settings = FakeSettingsRepository()

    private fun TestScope.repository(settings: FakeSettingsRepository = this@DefaultSourcesRepositoryTest.settings) =
        DefaultSourcesRepository(settings, backgroundScope, fetch = { requests++; answer() }, clock = { currentTime })

    private fun DefaultSourcesRepository.names() = sources.value.map { it.name }

    @Test
    fun withoutASavedList_thereAreNoSources_untilTheServerAnswers() = runTest {
        val repository = repository()
        advanceTimeBy(60_000)
        assertEquals(emptyList<String>(), repository.names())
        assertEquals("off screen, nothing is fetched", 0, requests)

        repository.setUpdating(true)
        runCurrent()

        val (first, second) = repository.sources.value
        assertEquals(TestSources.ALTININ, first.type)
        assertEquals("ALTININ", first.type.name)
        assertEquals("rate types this version doesn't know are skipped", listOf(RateType.USD), first.supportedRates)
        assertEquals(SourceColor(0xFFD4AF37.toInt(), 0xFFD4AF38.toInt()), first.color)
        assertEquals(listOf(true, false), listOf(first.isEnabled, second.isEnabled))
        assertEquals(listOf(true, false), listOf(first.isAverage, second.isAverage))
        assertEquals("only web sites are kept", listOf("https://altin.example/", null), listOf(first.website, second.website))
        assertEquals("average sources take one chart line", listOf(0, 1), listOf(first.chartIndex, second.chartIndex))
    }

    @Test
    fun theLastList_isThereAtTheNextStart_withTheUsersChoice() = runTest {
        val first = repository()
        first.setUpdating(true)
        runCurrent()
        first.setEnabled(setOf(TestSources.YAPIKREDI))

        answer = { throw IOException("offline") }
        val second = repository()
        second.setUpdating(true)
        runCurrent()

        assertEquals(listOf("Yapı Kredi"), second.sources.value.filter { it.isEnabled }.map { it.name })
        assertTrue(second.loadFailed.value)
    }

    @Test
    fun aNewList_replacesTheOldOne_andKeepsTheUsersChoice() = runTest {
        val repository = repository()
        repository.setUpdating(true)
        runCurrent()
        repository.setEnabled(setOf(TestSources.YAPIKREDI))

        val newBank = altinIn.copy(id = 99, source = "NEWBANK", name = "New Bank")
        answer = { SourcesResponse(listOf(newBank, yapiKredi)) }
        advanceTimeBy(UPDATE_EVERY + 1)

        assertEquals(listOf("New Bank", "Yapı Kredi"), repository.names())
        assertEquals(listOf(false, true), repository.sources.value.map { it.isEnabled })
    }

    @Test
    fun failures_areRetried_lessAndLessOften_andOnlyOnScreen() = runTest {
        answer = { throw IOException("offline") }
        val repository = repository()
        repository.setUpdating(true)
        runCurrent()
        assertTrue(repository.loadFailed.value)
        assertEquals(1, requests)
        advanceTimeBy(4_001)
        assertEquals(2, requests)
        advanceTimeBy(4_001)
        assertEquals(2, requests)

        repository.setUpdating(false)
        advanceTimeBy(UPDATE_EVERY)
        assertEquals(2, requests)

        answer = { SourcesResponse(listOf(altinIn)) }
        repository.setUpdating(true)
        runCurrent()
        assertEquals(listOf("Altın.in"), repository.names())
        assertFalse(repository.loadFailed.value)
    }

    @Test
    fun aRecentList_isNotFetchedAgainOnResume() = runTest {
        val repository = repository()
        repository.setUpdating(true)
        // A configuration change resumes the new activity without a stop.
        repository.setUpdating(true)
        runCurrent()
        repository.setUpdating(false)
        advanceTimeBy(60_000)
        repository.setUpdating(true)
        runCurrent()
        assertEquals(1, requests)
        advanceTimeBy(UPDATE_EVERY)
        assertEquals(2, requests)
    }

    @Test
    fun anUnusableAnswerOrSavedList_countsAsNone() = runTest {
        val repository = repository(FakeSettingsRepository(sourceList = "not json"))
        answer = { SourcesResponse(emptyList()) }
        repository.setUpdating(true)
        runCurrent()
        assertEquals(emptyList<String>(), repository.names())
        assertTrue(repository.loadFailed.value)
    }
}
